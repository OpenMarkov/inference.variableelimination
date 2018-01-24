/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination.tasks;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.inference.tasks.Evaluation;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoSuperValueNode;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.*;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;
import org.openmarkov.inference.variableElimination.VariableEliminationCore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Task: Evaluation
 *
 * Input: a symmetric network (usually containing decisions and utility nodes)
 * Optional input: pre-resolution evidence (E), imposed policies,
 * and observable variables (O) [for the evaluation of DANs]
 *
 * Output: the global expected utility U(E,O), the probability P(E,O),
 * and the optimal policies (a table for each decision)
 *
 * @author mluque
 * @author fjdiez
 * @author marias
 *
 * @author jperez-martin
 * @author artasom
 */

public class VEEvaluation implements Evaluation {

    private VariableEliminationCore variableEliminationCore = null;
    private ProbNet probNet;

    private EvidenceCase preResolutionEvidence;
    private List<Variable> conditioningVariables;
    private boolean isTemporal;
    private HeuristicFactory heuristicFactory;
    private boolean resolved = false;
    private Variable decisionVariable;


    public VEEvaluation(ProbNet network) throws IncompatibleEvidenceException, UnexpectedInferenceException {
        this.probNet = network.copy();
        initializeAdditionalConstraints();
        initializeNetworkTypesApplicable();
    }

    /**
     * Preprocess the network and run the algorithm
     * @throws IncompatibleEvidenceException
     * @throws UnexpectedInferenceException
     */
    private void resolve () throws IncompatibleEvidenceException, UnexpectedInferenceException, NotEvaluableNetworkException {
        setHeuristicFactory(new HeuristicFactory() {
            @Override
            public EliminationHeuristic getHeuristic(ProbNet probNet, List<List<Variable>> variables) {
                return new SimpleElimination(probNet, variables);
            }
        });

        isTemporal = !probNet.hasConstraint(OnlyAtemporalVariables.class);

        generalPreprocessing();
        exactAlgorithmsPreprocessing();

        ProbNet markovNetworkInference = TaskUtilities.projectTablesAndBuildMarkovDecisionNetwork(probNet, getPreResolutionEvidence());

        // Build list of variables to eliminate
        List<Variable> variablesToEliminate = probNet.getChanceAndDecisionVariables();

        // If the user sets a decision variable, remove from variables to eliminate
        if (decisionVariable != null) {
        	variablesToEliminate.remove(decisionVariable);
        }

        // Create heuristic instance
        EliminationHeuristic heuristic = getHeuristic(this.probNet, new ArrayList<Variable>(),
                getPreResolutionEvidence().getVariables(),conditioningVariables,variablesToEliminate);

        variableEliminationCore = new VariableEliminationCore(this.probNet, heuristic, true);
        resolved = true;
    }


    /**
     * This operations transform a PGM into another PGM of the same type that can be evaluated by the algorithm
     */
    private void generalPreprocessing() throws NotEvaluableNetworkException {

        // 1. Check the consistency:
        checkNetworkConsistency(probNet);
        checkEvidenceConsistency();

        // 2. If the network has temporal nodes, expand the network to the specified horizon.
        if (isTemporal) {
            probNet = TaskUtilities.expandNetwork(probNet, isTemporal);
        }

        //TODO - 3. Convert the decision nodes with imposed policies into chance nodes

        // 4. Extend the pre-resolution evidence (the post-resolution evidence is not taken into account). Some potentials may generate pre-resolution findings; for example, a delta potential or a table in which the probability of one of the values (states) of the variables is 1.
        probNet = TaskUtilities.extendPreResolutionEvidence(probNet, getPreResolutionEvidence());

        // 5. If the network has temporal nodes, apply discounts.
        probNet = TaskUtilities.applyDiscounts(probNet, isTemporal);

        // 6. Scale each utility according to the corresponding criterion. If the network has several criteria, this step joins them into one criterion (usually one of the original criteria) or two (cost and effectiveness).
        if (probNet.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType().equals(MulticriteriaOptions.Type.UNICRITERION)) {
            probNet = TaskUtilities.scaleUtilitiesUnicriterion(probNet);
        } else {
            probNet = TaskUtilities.scaleUtilitiesCostEffectiveness(probNet);
        }

        probNet = TaskUtilities.applyTransitionTime(probNet, isTemporal);
    }

    /**
     * This procedure is used by all exact algorithms: variable elimination, clustering, arc reversal, etc. It consists of three steps:

     1. Absorb intermediate numeric nodes recursively, when possible.
     2. Discretize the non-observed numeric variables.
     3. Extend of the pre-resolution evidence for the new potentials.
     */
    private void exactAlgorithmsPreprocessing() {
        probNet = TaskUtilities.removeSuperValueNodes(probNet,getPreResolutionEvidence());
        probNet = TaskUtilities.discretizeNonObservedNumericVariables(probNet, getPreResolutionEvidence());
    }

    /**
     * Creates an heuristic associated to <code>network</code>
     *
     * @param markovNetworkInference <code>MarkovDecisionNetwork</code>
     * @param queryVariables <code>List<Variable></code>
     * @param evidenceVariables <code>List<Variable></code>
     * @param conditioningVariables <code>List<Variable></code>
     * @param variablesToEliminate <code>List<Variable></code>
     * @return <code>EliminationHeuristic</code>
     */
    protected EliminationHeuristic getHeuristic(ProbNet markovNetworkInference,
                                                List<Variable> queryVariables, List<Variable> evidenceVariables,
                                                List<Variable> conditioningVariables, List<Variable> variablesToEliminate) {
        List<List<Variable>> projectedOrderVariables = BasicOperations.projectPartialOrder(
                this.probNet, queryVariables, evidenceVariables, conditioningVariables, variablesToEliminate);

        return heuristicFactory.getHeuristic(markovNetworkInference, projectedOrderVariables);
    }

    @Override
    public TablePotential getProbability() throws IncompatibleEvidenceException, UnexpectedInferenceException, NotEvaluableNetworkException {
        if (resolved) {
            return variableEliminationCore.getProbability();
        } else {
            resolve();
            return variableEliminationCore.getProbability();
        }
    }

    @Override
    public TablePotential getUtility() throws UnexpectedInferenceException, IncompatibleEvidenceException, NotEvaluableNetworkException {
        if (resolved) {
            return variableEliminationCore.getUtility();
        } else {
            resolve();
            return variableEliminationCore.getUtility();
        }
    }

    @Override
    public Potential getOptimalPolicy(Variable decisionVariable) throws UnexpectedInferenceException, IncompatibleEvidenceException, NotEvaluableNetworkException {
        if (resolved) {
            return variableEliminationCore.getOptimalPolicy(decisionVariable);
        } else {
            resolve();
            return variableEliminationCore.getOptimalPolicy(decisionVariable);
        }
    }

    @Override
    public HashMap<Variable, Potential> getOptimalPolicies() throws UnexpectedInferenceException, IncompatibleEvidenceException, NotEvaluableNetworkException {
        if (resolved) {
            return (HashMap<Variable, Potential>) variableEliminationCore.getOptimalPolicies();
        } else {
            resolve();
            return (HashMap<Variable, Potential>) variableEliminationCore.getOptimalPolicies();
        }
    }

    /**
     * @return A new <code>ArrayList</code> of <code>PNConstraint</code>.
     */
    public List<PNConstraint> initializeAdditionalConstraints() {
        List<PNConstraint> constraints = new ArrayList<>();
        constraints.add(new NoMixedParents());
        constraints.add(new NoSuperValueNode());
        return constraints;
    }

    /**
     * @return An <code>ArrayList</code> of <code>NetworkType</code> where the
     *         algorithm can be applied: Bayesian networks and influence
     *         diagrams.
     */
    public List<NetworkType> initializeNetworkTypesApplicable() {
        List<NetworkType> networkTypes = new ArrayList<>();
        networkTypes.add(BayesianNetworkType.getUniqueInstance());
        networkTypes.add(InfluenceDiagramType.getUniqueInstance());
        networkTypes.add(MIDType.getUniqueInstance());

        if(probNet.getNetworkType().equals(DecisionAnalysisNetworkType.getUniqueInstance())) {
            //if (!ProbNetOperations.hasOrderAsymmetry(probNet) && !ProbNetOperations.hasStructuralAsymmetry(probNet)) {
                networkTypes.add(DecisionAnalysisNetworkType.getUniqueInstance());
            //}
        }
        return networkTypes;
    }

    @Override
    public boolean checkEvidenceConsistency() {
        return false;
    }

    @Override
    public boolean checkPoliciesConsistency() {
        return false;
    }

    public EvidenceCase getPreResolutionEvidence() {
        return preResolutionEvidence;
    }

    public void setPreResolutionEvidence(EvidenceCase preResolutionEvidence) {
        this.preResolutionEvidence = preResolutionEvidence;
    }

    public List<Variable> getConditioningVariables() {
        return conditioningVariables;
    }

    public void setConditioningVariables(List<Variable> conditioningVariables) {
        this.conditioningVariables = conditioningVariables;
    }

    @Override
    public void setHeuristicFactory(HeuristicFactory heuristicFactory) {
        this.heuristicFactory = heuristicFactory;
    }

    @Override
    public void checkNetworkConsistency(ProbNet probNet) throws NotEvaluableNetworkException {
        boolean isApplicable;

        List<NetworkType> networkTypes = initializeNetworkTypesApplicable();

        isApplicable = false;
        NetworkType networkType = probNet.getNetworkType();
        // Check that there is a network type applicable equal to type of probNet
        for (int i = 0; (i < networkTypes.size()) && !isApplicable; i++) {
            isApplicable = networkType == networkTypes.get(i);
        }

        if (!isApplicable) {
            throw new NotEvaluableNetworkException("This algorithm cannot evaluate this network because" +
                    "the network is of type " + networkType.toString() + ".");
        } else {
            // Check that the probNet satisfies the specific constraints of the algorithm
            List<PNConstraint> additionalConstraints = initializeAdditionalConstraints();

            List<PNConstraint> notEvaluableConstraints = new ArrayList<>();
            for (PNConstraint pnConstraint : additionalConstraints) {
                if (!pnConstraint.checkProbNet(probNet)) {
                    if (pnConstraint.getClass().equals(NoSuperValueNode.class)) {
                        throw new NotEvaluableNetworkException("Evaluation of supervalue nodes is temporarily disabled.");
                    }
                    notEvaluableConstraints.add(pnConstraint);
                }
            }

            if (notEvaluableConstraints.size() != 0) {
                String notEvaluableMessage = "This algorithm cannot evaluate this network because the network does " +
                        "not satisfy the following constraints:\n";
                for(PNConstraint pnConstraint : notEvaluableConstraints) {
                    notEvaluableMessage += pnConstraint.toString() + "\n";
                }
                throw new NotEvaluableNetworkException(notEvaluableMessage);
            }
        }
    }

    public void setDecisionVariable(Variable decisionVariable) {
        this.decisionVariable = decisionVariable;
    }
}