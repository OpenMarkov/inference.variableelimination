package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.variableElimination.VarElimination;


@SuppressWarnings("serial")
/** Removes a decision node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveDecisionNodeVEEdit extends CRemoveNodeVEEdit {

	public CRemoveDecisionNodeVEEdit(ProbNet probNet, 
			Variable variableToDelete, VarElimination varElimination,boolean isLastVariable) {
		super(probNet,variableToDelete,varElimination,CRemoveDecisionNodeVEEdit.class,isLastVariable);
	
	}

	
	public CRemoveDecisionNodeVEEdit(ProbNet probNet, 
			Variable variableToDelete, VarElimination varElimination) {
		this(probNet,variableToDelete,varElimination,false);
	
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
		// TODO Auto-generated method stub
		return null;
	}

}
