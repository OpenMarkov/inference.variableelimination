package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.openmarkov.core.action.AddPotentialEdit;
import org.openmarkov.core.action.PNEdit;
import org.openmarkov.core.action.RemoveNodeEdit;
import org.openmarkov.core.action.RemovePotentialEdit;
import org.openmarkov.core.action.UsesVariable;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.model.CEP;
import org.openmarkov.inference.variableElimination.operation.CEPotentialOperation;

@SuppressWarnings("serial")
public class CERemoveDecisionVariable extends CERemoveVariableEdit implements PNEdit, UsesVariable  {

	// Attributes
	private CEP lambdaIntervals = null;
	
	private HashMap<Variable, ? extends TablePotential> optimalStrategy;

	private GTablePotential<CEP> cePotential = null;

	// Constructor
	/**
	 * @param probNet. <code>ProbNet</code>
	 * @param variableToDelete. <code>Variable</code>
	 * @param optimalStrategy. <code>HashMap key = Variable, value = GTablePotential of CEPartition</code> 
	 */
	public CERemoveDecisionVariable(MarkovDecisionNetwork probNet, Variable decisionVariable, 
			HashMap<Variable, ? extends TablePotential> optimalStrategy) {
		super(probNet, decisionVariable);
		this.optimalStrategy = optimalStrategy;
	}

	// Methods
	@SuppressWarnings("unchecked")
	@Override
	public void generateEdits() {
		// Gets all the potentials that depends on variableToDelete. 
		List<Potential> probPotentials = probNet.getProbPotentials(variable);
		// There is only one potential
		cePotential = (GTablePotential<CEP>) probNet.getUtilityPotentials(variable).get(0);
		Variable utilityVariable = cePotential.getUtilityVariable();
		
		// Remove the variable from the graph
		Node nodeToDelete = probNet.getNode(variable);
		for (Potential probPotential : probPotentials) {
			this.addEdit(new RemovePotentialEdit(probNet, probPotential));
		}
		this.addEdit(new RemovePotentialEdit(probNet, cePotential));
		this.addEdit(new RemoveNodeEdit(probNet, nodeToDelete));
		// convert to a list of TablePotential
		List<TablePotential> tablePotentialList = new ArrayList<TablePotential>(probPotentials.size());
		for (Potential probPotential : probPotentials) {
			tablePotentialList.add((TablePotential)probPotential);
		}
		// computes the new probability potentials
		TablePotential joinProb = null;
		if (tablePotentialList.size() > 0) {
			joinProb = DiscretePotentialOperations.multiply(tablePotentialList);
		}
		
		// marginalize
		TablePotential maximizedPotential = null;
		if (joinProb != null) {
			List<Variable> variablesToKeep = joinProb.getVariables();
			variablesToKeep.remove(variable);
			List<Variable> variablesToEliminate = new ArrayList<Variable>();
			variablesToEliminate.add(variable);
			List<Potential> joinProbPotentials = new ArrayList<Potential>();
			joinProbPotentials.add(joinProb);

			maximizedPotential = (TablePotential) DiscretePotentialOperations
				.multiplyAndMaximize(joinProbPotentials, variablesToKeep, variable)[0];

			TablePotential normalizedProb =	(TablePotential) DiscretePotentialOperations
				.divide(joinProb, maximizedPotential);
			// computes the new utility
			List<Potential> probAndUtility = new ArrayList<Potential>();
			probAndUtility.add(normalizedProb); 
			probAndUtility.add(cePotential);
			cePotential = CEPotentialOperation.multiply(cePotential, normalizedProb);
		}
		try {
			cePotential = CEPotentialOperation.ceMaximize(cePotential, variable);
		} catch (PotentialOperationException e) {
			e.printStackTrace();
		}
		cePotential.setPotentialRole(PotentialRole.UTILITY);
		cePotential.setUtilityVariable(utilityVariable);

		// adds the new potentials to the network
		optimalStrategy.put(variable, cePotential);
		if (cePotential.getTableSize() > 1) {
			if (maximizedPotential != null) {
				this.addEdit(new AddPotentialEdit(probNet, maximizedPotential));
			}
			this.addEdit(new AddPotentialEdit(probNet, cePotential));
		} else { // the end
			globalUtility = cePotential.elementTable.get(0);
			lambdaIntervals = cePotential.elementTable.get(0);
		}
	}

	@Override
	public Variable getVariable() {
		return variable;
	}
	
	/** @return <code>PartitionLCE</code> */
	public CEP getFinalCEP() {
		return lambdaIntervals;
	}

}
