/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithmScheme;
import org.openmarkov.core.inference.PartialOrder;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;

import java.util.*;

/**
 * Variable elimination algorithm scheme for Bayesian networks and influence diagrams.
 *
 * @author mluque
 * @author fjdiez
 * @author marias
 */
public class VariableEliminationScheme extends InferenceAlgorithmScheme {

    /** This is a copy of the <code>ProbNet</code> received. */
    protected ProbNet probNet;
    /** For undo/redo operations. */
    protected PNESupport pNESupport;

    // ** OUTPUTS OF THE RESOLUTION PHASE **//
    private HashMap<Variable, Potential> strategy;
    private TablePotential globalUtility;

    /**
     * It indicates if it is allowed to use coalescence in the Interventions obtained from the evaluation
     */
    protected boolean useCoalescedInterventions;

    public VariableEliminationScheme(ProbNet probNet,
                                     EliminationHeuristic heuristic,
                                     EvidenceCase evidence,
                                     List<Variable> variablesToEliminate)
            throws NotEvaluableNetworkException {
        super(probNet);
        this.probNet = probNet.copy();
        this.pNESupport = this.probNet.getPNESupport();
        strategy = new HashMap<>();
        globalUtility = null;
        setConditioningVariables(new ArrayList<Variable>());
        useCoalescedInterventions = true;
        //setHeuristicFactory(heuristicFactory);
        this.heuristic = heuristic;
        this.evidence = evidence;
        this.variablesToEliminate = variablesToEliminate;
    }

    protected TablePotential performVariableEliminationScheme(
            List<Variable> queryVariables, EvidenceCase evidence,
            List<Variable> conditioningVariables, List<Variable> variablesToEliminate,
            MarkovDecisionNetwork markovNetworkInference,boolean allowToFinishVE) throws IncompatibleEvidenceException{
        return performVariableEliminationScheme(queryVariables,evidence,conditioningVariables,
                markovNetworkInference,allowToFinishVE,null);
    }


    public TablePotential performVariableEliminationScheme(
            List<Variable> queryVariables,
            EvidenceCase evidence,
            List<Variable> conditioningVariables,
            MarkovDecisionNetwork markovNetworkInference,
            boolean allowToFinishVE, List<Variable> decisionsUntilEnd)
            throws IncompatibleEvidenceException {

        TablePotential posteriorUtility = null;
        boolean isLastVariable;

        variablesToEliminate.removeAll(evidence.getVariables());
        variablesToEliminate.removeAll(conditioningVariables);
        variablesToEliminate = cleanVariablesToEliminateFromVarsNotInMarkovNetwork(variablesToEliminate,markovNetworkInference);

        // Create heuristic instance
        //heuristic = heuristicFactory(markovNetworkInference, queryVariables,
        //		evidence.getVariables(), conditioningVariables, variablesToEliminate);

        int numVariablesToEliminate = variablesToEliminate.size();

        // Eliminate variables one by one
        // Suscribe the heuristic as listener of edits
        markovNetworkInference.getPNESupport().addUndoableEditListener(heuristic);
        int numEliminatedVariables = 0;
        Variable variableToDelete = heuristic.getVariableToDelete();

        recordStatistics();

        while (variableToDelete != null) { // && numEliminatedVariables < numVariablesToEliminate
            isLastVariable = numVariablesToEliminate - numEliminatedVariables == 1;
            List<Variable> futureDecisionsUntilEnd = getOrderedFutureDecisions(markovNetworkInference.getPartialOrder(),variableToDelete,decisionsUntilEnd);
            posteriorUtility = eliminateVariable(variableToDelete, isLastVariable&&allowToFinishVE,
                    markovNetworkInference,futureDecisionsUntilEnd);
            ++numEliminatedVariables;
            variableToDelete = heuristic.getVariableToDelete();
        }

        recordStatistics();
        // Unsuscribe heuristic from PNESupport
        markovNetworkInference.getPNESupport().removeUndoableEditListener(heuristic);
        return posteriorUtility;
    }

    private List<Variable> cleanVariablesToEliminateFromVarsNotInMarkovNetwork(List<Variable> variablesToEliminate,
                                                                               MarkovDecisionNetwork markovNetworkInference) {
        List<Variable> intersection;
        List<Variable> markovVariables = markovNetworkInference.getVariables();

        intersection = new ArrayList<>();
        intersection.addAll(variablesToEliminate);
        for (Variable aux:variablesToEliminate){
            if (!markovVariables.contains(aux)){
                intersection.remove(aux);
            }
        }

        return intersection;
    }

    protected List<Variable> getOrderedFutureDecisions(PartialOrder partialOrder, Variable variableToDelete,
                                                       List<Variable> decisionsUntilEnd) {
        List<Variable> auxDecisionsUntilEnd = new ArrayList<>();
        auxDecisionsUntilEnd.addAll(decisionsUntilEnd);
        boolean found = false;
        List<List<Variable>> order = partialOrder.getOrder();
        for (int i = 0; i < order.size() && !found; i++) {
            List<Variable> variablesSet = order.get(i);
            for (int j = 0; j < variablesSet.size() && !found; j++) {
                auxDecisionsUntilEnd.remove(variablesSet.get(j));
                found = variablesSet.get(j) == variableToDelete;
            }
        }

        return auxDecisionsUntilEnd;
    }

    protected void recordStatistics() {


    }


    /**
     * @param variableToDelete variable
     * @param queryVariables list of variables
     */
    @SuppressWarnings("unused")
    private boolean stopVariableElimination(Variable variableToDelete, List<Variable> queryVariables) {
        return (variableToDelete == null);
    }


    /**
     * @param set a set of TablePotential
     * @return The list of utility potentials from a list of potentials
     */
    // TODO: remove???
    protected List<TablePotential> getUtilityPotentials(Set<TablePotential> set) {
        List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
        for (TablePotential potential : set) {
            if (potential.isUtility()) {
                utilityPotentials.add(potential);
            }
        }
        return utilityPotentials;
    }


    private TablePotential eliminateVariable(Variable variableToDelete,
                                             boolean isLastVariable, MarkovDecisionNetwork markovNetworkInference, List<Variable> decisionsUntilEnd) throws IncompatibleEvidenceException {

        NodeType nodeType = markovNetworkInference.getNode(variableToDelete).getNodeType();

        CRemoveNodeVEEdit edit = null;
        if (nodeType == NodeType.CHANCE) {
            edit = new CRemoveChanceNodeVEEdit(markovNetworkInference,variableToDelete, isLastVariable,useCoalescedInterventions,decisionsUntilEnd);
        } else if (nodeType == NodeType.DECISION) {
            edit = new CRemoveDecisionNodeVEEdit(markovNetworkInference, variableToDelete, isLastVariable,useCoalescedInterventions,decisionsUntilEnd);
        }

        try {
            markovNetworkInference.getPNESupport().doEdit(edit);
        } catch (DoEditException | NonProjectablePotentialException | WrongCriterionException e) {
            e.printStackTrace();
        }

        if (nodeType == NodeType.DECISION && edit.getPolicy() != null) {
            strategy.put(variableToDelete, edit.getPolicy());
        }
        return edit != null ? edit.getUtility() : null;
    }

    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return strategy;
    }
}