package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VarElimination;



@SuppressWarnings("serial")
/** Removes a chance node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveChanceNodeVEEdit extends CRemoveNodeVEEdit {
	
	
	public CRemoveChanceNodeVEEdit(ProbNet probNet, 
			Variable variableToDelete, VarElimination varElimination,boolean isLastVariable) {
		super(probNet,variableToDelete,varElimination,CRemoveChanceNodeVEEdit.class,isLastVariable);
	
	}

	
	public CRemoveChanceNodeVEEdit(ProbNet probNet, 
			Variable variableToDelete, VarElimination varElimination) {
		this(probNet,variableToDelete,varElimination,false);
	
	}


	
	@Override
	protected Potential calculateUtilityPotential(
			ArrayList<Potential> utilityPotentials)
			throws NotEnoughMemoryException {
		// TODO Auto-generated method stub
		return super.calculateUtilityPotential(utilityPotentials);
	}

	/** @return <code>String</code> */
	public String toString() {
		return new String("CRemoveChanceNodeVEEdit: " +	variableToDelete);
	}



	@Override
	protected void updateUtilityTablesIfNecessary(
			TablePotential normalizedProbPotential,
			ArrayList<Potential> utilityPotentials,
			boolean isNullNewMarginalizedProbPotential) {
		// TODO Auto-generated method stub
		
	}

	@Override
	protected TablePotential auxMarginalizePotentials(
			Variable variableToDelete2, ArrayList<Potential> arrayListPotentials)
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
		
		variablesToKeep.remove(variableToDelete);
		ArrayList<Variable> variablesToEliminate =new ArrayList<Variable>();
		variablesToEliminate.add(variableToDelete);
				

				TablePotential marginalizedPotential = 
					(TablePotential) DiscretePotentialOperations
					.multiplyAndMarginalize(
							arrayListPotentials, variablesToKeep, variablesToEliminate);
				
				return marginalizedPotential;
	}


}
