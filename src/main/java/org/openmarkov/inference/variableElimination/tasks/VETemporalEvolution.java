package org.openmarkov.inference.variableElimination.tasks;

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.*;
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.inference.tasks.TemporalEvolution;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoSuperValueNode;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.core.inference.tasks.TaskUtilities;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * @author jperez-martin
 */
public class VETemporalEvolution implements TemporalEvolution {

	private HashMap<Variable, TablePotential> posteriorValues;
	private EvidenceCase networkEvidence;
	private ProbNet probNet;
	private PNESupport pNESupport;

	/**
	 * @param network The network used in the inference
	 * @throws NotEvaluableNetworkException
	 */
	public VETemporalEvolution(ProbNet network, Variable temporalVariable, EvidenceCase preResolutionEvidence,
			Variable decisionVariable) throws NotEvaluableNetworkException {
		this.probNet = network.copy();

		this.networkEvidence = new EvidenceCase(preResolutionEvidence);
		this.pNESupport = this.probNet.getPNESupport();

		this.probNet = TaskUtilities.expandNetwork(this.probNet, true);

		List<Variable> variablesOfInterest = new ArrayList<>();
		for (int i = 0; i <= probNet.getInferenceOptions().getTemporalOptions().getNumberOfSlices(); i++) {
			Variable variableInSlice = null;
			try {
				// if the variable exists in this slice add to variables of intereset
				variableInSlice = this.probNet.getVariable(temporalVariable.getBaseName(), i);
				if (variableInSlice != null) {
					variablesOfInterest.add(variableInSlice);
				}
			} catch (NodeNotFoundException e) {
				//                e.printStackTrace();
			}

		}

		try {
			VEPropagation vePosteriorValues = null;
			if (decisionVariable != null) {
				vePosteriorValues = new VEPropagation(this.probNet);
				vePosteriorValues.setVariablesOfInterest(variablesOfInterest);
				vePosteriorValues.setPreResolutionEvidence(this.networkEvidence);
				vePosteriorValues.setConditioningVariables(Collections.singletonList(decisionVariable));
			} else {
				vePosteriorValues = new VEPropagation(this.probNet);
				vePosteriorValues.setVariablesOfInterest(variablesOfInterest);
				vePosteriorValues.setPreResolutionEvidence(this.networkEvidence);
			}
			posteriorValues = vePosteriorValues.getPosteriorValues();
		} catch (IncompatibleEvidenceException e) {
			e.printStackTrace();
		}
	}

	public ProbNet getExpandedNetwork() {
		return this.probNet;
	}



	@Override public HashMap<Variable, TablePotential> getTemporalEvolution()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		return null;
	}

	@Override public void setPreResolutionEvidence(EvidenceCase preresolutionEvidence) {

	}

	@Override public void setConditioningVariables(List<Variable> conditioningVariables) {

	}
}
