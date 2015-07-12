package org.openmarkov.inference.variableElimination.action;

import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.variableElimination.model.CEP;

/** @author Manuel Arias */
public class CRemoveVariableEdit extends CompoundPNEdit {

	// Attributes
	protected Variable variable;

    protected NodeType nodeType;

    protected TablePotential globalUtilityPotential;
    
    protected CEP globalCEP;
    
    protected GTablePotential<CEP> globalCEPPotential;
    
    protected TablePotential policy;

    // Constructor
    /**
     * @param probNet
     * @param variable
     */
    public CRemoveVariableEdit(ProbNet probNet, Variable variable) {
		super(probNet);
		this.variable = variable;
		this.nodeType = probNet.getNode(variable).getNodeType();
	}

	@Override
	public void generateEdits() throws NonProjectablePotentialException,
			WrongCriterionException {
	}
	
	/**
	 * @return <code>CEPartition</code>
	 */
	public CEP getGlobalCEP() {
		return globalCEP;
	}
	
	public TablePotential getGlobalUtility() {
		return globalUtilityPotential;
	}

	public Variable getVariable() {
		return variable;
	}
	
	public TablePotential getPolicy() {
		return policy;
	}

}
