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
import org.openmarkov.core.inference.tasks.OptimalIntervention;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoSuperValueNode;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.type.*;

import java.util.ArrayList;
import java.util.List;

/**
 * @author jperez-martin
 */
public class VEOptimalIntervention implements OptimalIntervention {

    private VEEvaluation veEvaluation = null;
    private ProbNet probNet;
    /**
     * @param probNet a network (usually containing decisions and utility nodes)
     * @throws NotEvaluableNetworkException
     */
    public VEOptimalIntervention(ProbNet probNet) throws NotEvaluableNetworkException, IncompatibleEvidenceException {
        this(probNet, new EvidenceCase());
    }

    /**
     * @param network  a network (usually containing decisions and utility nodes)
     * @param preResolutionEvidence pre-resolution evidence
     * @throws NotEvaluableNetworkException
     */
    public VEOptimalIntervention(ProbNet network, EvidenceCase preResolutionEvidence) throws NotEvaluableNetworkException, IncompatibleEvidenceException {
        probNet = network.copy();

        try {
            veEvaluation = new VEEvaluation(network);
            veEvaluation.setPreResolutionEvidence(preResolutionEvidence);
        } catch (UnexpectedInferenceException e) {
            e.printStackTrace();
        }
    }

    @Override
    public Intervention getOptimalIntervention() throws IncompatibleEvidenceException, UnexpectedInferenceException, NotEvaluableNetworkException {
        return veEvaluation.getUtility().interventions[0];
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
        if(probNet.getNetworkType().equals(DecisionAnalysisNetworkType.getUniqueInstance())) {
            if (!ProbNetOperations.hasOrderAsymmetry(probNet) && !ProbNetOperations.hasStructuralAsymmetry(probNet)) {
                networkTypes.add(DecisionAnalysisNetworkType.getUniqueInstance());
            }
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
}
