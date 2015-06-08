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

	@SuppressWarnings("unused")
	public CRemoveDecisionNodeVEEdit(MarkovDecisionNetwork probNet , Variable variableToDelete) {
		super(probNet, variableToDelete);
	}

	@Override
	protected List<TablePotential> marginalizeOutVariable(
			Variable varToMarginalize, 
			List<TablePotential> potentials) {
		return DiscretePotentialOperations.maxOutVariable(varToMarginalize, potentials,false);
		
	}

}
