package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;



@SuppressWarnings("serial")
/** Removes a chance node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveChanceNodeVEEdit extends CRemoveNodeVEEdit {
	
	
	public CRemoveChanceNodeVEEdit(ProbNet probNet,ArrayList<TablePotential> constantPotentials,InferencePurpose purpose, 
			Variable variableToDelete, VariableElimination varElimination,boolean isLastVariable,InferenceState inferenceState) {
		super(probNet,constantPotentials,purpose,variableToDelete,varElimination,CRemoveChanceNodeVEEdit.class,isLastVariable,inferenceState);
	
	}

	
	public CRemoveChanceNodeVEEdit(ProbNet probNet,ArrayList<TablePotential> constantPotentials,InferencePurpose purpose, 
			Variable variableToDelete, VariableElimination varElimination,InferenceState inferenceState) {
		this(probNet,constantPotentials,purpose,variableToDelete,varElimination,false,inferenceState);
	
	}


	/** @return <code>String</code> */
	public String toString() {
		return new String("CRemoveChanceNodeVEEdit: " +	variable);
	}




	/*@Override
	protected TablePotential auxMarginalizePotentials(ArrayList<Potential> arrayListPotentials)
			throws NotEnoughMemoryException {
		ArrayList<Variable> variablesToKeep = new ArrayList<Variable>();
		for (Potential auxPot:arrayListPotentials){
			ArrayList<Variable> auxArrayVariables = auxPot.getVariables();
			for (Variable auxVar:auxArrayVariables){
				if (!variablesToKeep.contains(auxVar)){
					variablesToKeep.add(auxVar);
				}
			}
		}
		
		variablesToKeep.remove(variable);
		ArrayList<Variable> variablesToEliminate =new ArrayList<Variable>();
		variablesToEliminate.add(variable);
				

				TablePotential marginalizedPotential = 
					(TablePotential) DiscretePotentialOperations
					.multiplyAndMarginalize(
							arrayListPotentials, variablesToKeep, variablesToEliminate);
				
				return marginalizedPotential;
	}*/

	@Override
	protected TablePotential auxMarginalizePotentials(ArrayList<TablePotential> arrayListPotentials)
			throws NotEnoughMemoryException {

				TablePotential marginalizedPotential = 
					(TablePotential) DiscretePotentialOperations
					.multiplyAndMarginalize(
							arrayListPotentials, variable);
				
				return marginalizedPotential;
	}


	

}
