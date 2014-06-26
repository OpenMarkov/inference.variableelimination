package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;
import java.util.List;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit.PotentialsAfterElimination;

@SuppressWarnings("serial")
/** Removes a chance node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveChanceNodeVEEdit extends CRemoveNodeVEEdit {

	public CRemoveChanceNodeVEEdit(MarkovDecisionNetwork probNet, 
			InferencePurpose purpose, Variable variableToDelete, boolean isLastVariable,
			InferenceState inferenceState) {

		super(probNet, purpose, variableToDelete, isLastVariable,
				inferenceState);
	}

	public CRemoveChanceNodeVEEdit(MarkovDecisionNetwork probNet, InferencePurpose purpose, Variable variableToDelete, InferenceState inferenceState) {

		this(probNet, purpose, variableToDelete, false, inferenceState);
	}

	/*@Override
	protected TablePotential marginalizePotentials(List<TablePotential> potentials) {

		return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variable);
	}*/

	@Override
	public String toString() {
		return new String("CRemoveChanceNodeVEEdit: " + variable);
	}
	
	  
    
	
	@Override
	protected List<TablePotential> marginalizeOutVariable(Variable varToMarginalize, List<TablePotential> potentials) {
		return DiscretePotentialOperations.sumOutVariable(varToMarginalize,potentials);
	}

	

}
