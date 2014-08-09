package org.openmarkov.inference.variableElimination.action;

import java.util.List;

import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;

/** 
 * Removes a decision node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
@SuppressWarnings("serial")
public class CRemoveDecisionNodeVEEdit extends CRemoveNodeVEEdit {

	public CRemoveDecisionNodeVEEdit(MarkovDecisionNetwork probNet, InferencePurpose purpose, Variable variableToDelete, boolean isLastVariable,
			InferenceState inferenceState,boolean useCoalescedInterventions, VariableElimination algorithm) {
		
		super(probNet, purpose, variableToDelete, isLastVariable, inferenceState,useCoalescedInterventions,algorithm);
	}

	public CRemoveDecisionNodeVEEdit(MarkovDecisionNetwork probNet, InferencePurpose purpose, Variable variableToDelete, InferenceState inferenceState,boolean useCoalescedInterventions, VariableElimination algorithm) {
		
		this(probNet, purpose, variableToDelete, false, inferenceState, useCoalescedInterventions,algorithm);
	}

/*	@Override
	protected TablePotential marginalizePotentials(List<TablePotential> potentials) {

		TablePotential[] newPotentials = DiscretePotentialOperations.multiplyAndMaximizeUniformly(
				potentials, variable);
		if (DiscretePotentialOperations.isThereAUtilityPotential(potentials)) {
			// Save the policy
			policy = newPotentials[1];
		}
		return newPotentials[0];
	}*/

	@Override
	protected List<TablePotential> marginalizeOutVariable(Variable varToMarginalize, List<TablePotential> potentials) {
		return DiscretePotentialOperations.maxOutVariable(varToMarginalize, potentials,useCoalescedInterventions);
		
	}

}
