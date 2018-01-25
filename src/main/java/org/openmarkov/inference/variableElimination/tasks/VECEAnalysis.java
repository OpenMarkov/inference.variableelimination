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
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.tasks.CEAnalysis;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.inference.variableElimination.VariableEliminationCore;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jperez-martin
 */
public class VECEAnalysis extends VariableElimination implements CEAnalysis {

    private VariableEliminationCore variableEliminationCore = null;

    private Variable decision;

    private GTablePotential result;

    private boolean isUnicriterion;

    /**
     * @param network a symmetric network having at least two criteria (and usually decisions and utility nodes)
     * @throws NotEvaluableNetworkException
     * @throws IncompatibleEvidenceException
     * @throws UnexpectedInferenceException
     */
    public VECEAnalysis(ProbNet network)
            throws NotEvaluableNetworkException {
        super(network);
        isUnicriterion = false;
    }

    private void resolve() throws NotEvaluableNetworkException, IncompatibleEvidenceException, UnexpectedInferenceException {
        generalPreprocessing();
        exactAlgorithmsPreprocessing();

        ProbNet markovNetworkInference = TaskUtilities.projectTablesAndBuildMarkovDecisionNetwork(probNet, getPreResolutionEvidence());

        // Build list of variables to eliminate
        List<Variable> variablesToEliminate = probNet.getChanceAndDecisionVariables();
        // And remove the received decision from them
        if (decision != null) {
            variablesToEliminate.remove(decision);
        }
        //TODO: eliminate the observable variables (DANs)

        // Create heuristic instance
        EliminationHeuristic heuristic = heuristicFactory(markovNetworkInference, new ArrayList<Variable>(), getPreResolutionEvidence().getVariables(),
                getConditioningVariables(), variablesToEliminate);

        variableEliminationCore = new VariableEliminationCore(markovNetworkInference, heuristic, isUnicriterion);

        result = (GTablePotential) variableEliminationCore.getUtility();
    }


    @Override
    public GTablePotential getGTablePotential() throws UnexpectedInferenceException, NotEvaluableNetworkException, IncompatibleEvidenceException {
        if (result == null) {
            resolve();
            return result;
        }
        return result;
    }

    @Override
    public void setDecisionVariable(Variable decisionVariable) {
        this.decision = decisionVariable;
    }


    public void setDecision(Variable decision) {
        this.decision = decision;
    }
}
