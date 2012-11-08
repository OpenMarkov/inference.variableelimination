package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;


@SuppressWarnings("serial")
/** Removes a decision node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveDecisionNodeVEEdit extends CRemoveNodeVEEdit {

	public CRemoveDecisionNodeVEEdit(ProbNet probNet,
			ArrayList<TablePotential> constantPotentials,
			InferencePurpose purpose, Variable variableToDelete,
			VariableElimination varElimination, boolean isLastVariable,
			InferenceState inferenceState) {
		super(probNet, constantPotentials, purpose, variableToDelete,
				varElimination, CRemoveDecisionNodeVEEdit.class,
				isLastVariable, inferenceState);

	}

	
	public CRemoveDecisionNodeVEEdit(ProbNet probNet,ArrayList<TablePotential> constantPotentials,InferencePurpose purpose, 
			Variable variableToDelete, VariableElimination varElimination,InferenceState inferenceState) {
		this(probNet,constantPotentials,purpose,variableToDelete,varElimination,false,inferenceState);
	
	}


	@Override
	protected TablePotential auxMarginalizePotentials(ArrayList<TablePotential> arrayListPotentials) throws NotEnoughMemoryException {	
		
		TablePotential[] newPotentials = DiscretePotentialOperations
			    .multiplyAndMaximizeUniformly(arrayListPotentials, variable);
			TablePotential newPotential = 
				newPotentials[0];
		if (DiscretePotentialOperations.isThereAUtilityPotential(arrayListPotentials)){
			//Save the policy
			policy = newPotentials[1];
		}
		return newPotential;
	
	}
	
	/*private boolean isThereAUtilityPotential(
			ArrayList<Potential> arrayListPotentials) {
		boolean isThere = false;
		for (int i=0;(i<arrayListPotentials.size())&&!isThere;i++){
			isThere = arrayListPotentials.get(i).getPotentialRole()==PotentialRole.UTILITY;
		}
		return isThere;
	}
*/


}
