package org.openmarkov.inference.variableElimination.action;

import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.inference.variableElimination.model.CEP;

/**
 * @author Manuel Arias
 * Base class to remove chance and decision variables in a cost-effectiveness network.
 */
@SuppressWarnings("serial")
public class CERemoveVariableEdit extends CompoundPNEdit {

	// Attributes
	protected CEP globalUtility = null;
	
	protected Variable variable;
	
	// Constructor
	/**
	 * @param probNet
	 */
	public CERemoveVariableEdit(ProbNet probNet, Variable variable) {
		super(probNet);
		this.variable = variable;
	}

	// Methods
	/**
	 * @return <code>CEPartition</code>
	 */
	public CEP getGlobalUtility() {
		return globalUtility;
	}

	@Override
	public void generateEdits() throws NonProjectablePotentialException, WrongCriterionException {
	}
	
	public String toString() {
		return variable.toString();
	}
	
}
