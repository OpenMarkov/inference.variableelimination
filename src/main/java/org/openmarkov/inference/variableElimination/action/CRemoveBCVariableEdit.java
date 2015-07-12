package org.openmarkov.inference.variableElimination.action;

import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.inference.variableElimination.model.CEP;

/**
 * @author Manuel Arias
 * Base class to remove chance and decision variables in a cost-effectiveness network.
 */
@SuppressWarnings("serial")
public class CRemoveBCVariableEdit extends CRemoveVariableEdit {

	// Attributes
	protected CEP globalCEP = null;
	
	protected GTablePotential<CEP> globalUtility;
	
	protected Variable variable;
	
	// Constructor
	/**
	 * @param probNet
	 */
	public CRemoveBCVariableEdit(ProbNet probNet, Variable variable) {
		super(probNet, variable);
	}

	// Methods
	@Override
	public void generateEdits() throws NonProjectablePotentialException, WrongCriterionException {
	}
	
	public String toString() {
		return variable.toString();
	}
	
}
