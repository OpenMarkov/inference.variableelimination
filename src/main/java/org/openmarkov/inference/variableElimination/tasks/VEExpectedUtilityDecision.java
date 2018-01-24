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
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.inference.tasks.ExpectedUtilityDecision;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoSuperValueNode;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;

import java.util.ArrayList;
import java.util.List;

/**
 * Task: resolution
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

public class VEExpectedUtilityDecision implements ExpectedUtilityDecision {

    private VEEvaluation veEvaluation;

    private List<Variable> orderedVariables;

    private ProbNet probNet;
    /**
     * @param network Probabilistic network to be resolved
     * @param decision The variable for which the expected utility is required
     *
     * @throws NotEvaluableNetworkException
     *             Constructor
     * @throws UnexpectedInferenceException
     * @throws IncompatibleEvidenceException
     */
    public VEExpectedUtilityDecision(ProbNet network, Variable decision)
    		throws NotEvaluableNetworkException, IncompatibleEvidenceException, UnexpectedInferenceException {
        probNet = network.copy();
        List<Variable> informationalPredecesors = ProbNetOperations.getInformationalPredecessors(probNet, decision);
        orderedVariables = new ArrayList<>();
        orderedVariables.addAll(informationalPredecesors);
        orderedVariables.remove(decision);
        orderedVariables.add(0, decision);

        try {
            veEvaluation = new VEEvaluation(network);
            veEvaluation.setConditioningVariables(informationalPredecesors);
        } catch (UnexpectedInferenceException e) {
            e.printStackTrace();
        }
    }

    @Override
    public TablePotential getExpectedUtility() throws UnexpectedInferenceException, NotEvaluableNetworkException, IncompatibleEvidenceException {
        return DiscretePotentialOperations.reorder(veEvaluation.getUtility(), orderedVariables);
    }

    @Override
    public void setHeuristicFactory(HeuristicFactory heuristicFactory) {

    }

    @Override
    public void checkNetworkConsistency(ProbNet probNet) throws NotEvaluableNetworkException {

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

}