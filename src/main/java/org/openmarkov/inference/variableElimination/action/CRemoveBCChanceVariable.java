package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;
import java.util.List;

import org.openmarkov.core.action.AddPotentialEdit;
import org.openmarkov.core.action.PNEdit;
import org.openmarkov.core.action.RemoveNodeEdit;
import org.openmarkov.core.action.RemovePotentialEdit;
import org.openmarkov.core.action.UsesVariable;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.WrongCriterionException;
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
public class CRemoveBCChanceVariable  extends CRemoveBCVariableEdit implements PNEdit, UsesVariable {

	private GTablePotential<CEP> utilityPotential = null;
	
	public CRemoveBCChanceVariable(ProbNet probNet, Variable chanceVariable) {
		super(probNet, chanceVariable);
	}

	@Override
	public Variable getVariable() {
		return variable;
	}

	@SuppressWarnings("unchecked")
	@Override
	public void generateEdits() throws NonProjectablePotentialException, WrongCriterionException {
		// Gets all the potentials that depends on variableToDelete. 
		List<Potential> probPotentialsVariable = probNet.getProbPotentials(variable);
		
		// Remove the variable from the graph
		Node nodeToDelete = probNet.getNode(variable);
		for (Potential probPotential : probPotentialsVariable) {
			addEdit(new RemovePotentialEdit(probNet, probPotential));
		}

		addEdit(new RemoveNodeEdit(probNet, nodeToDelete));
		
		// computes the new probability potentials
		TablePotential joinProb = DiscretePotentialOperations.multiply(getTablePotentialList(probPotentialsVariable));
		joinProb.setPotentialRole(PotentialRole.JOINT_PROBABILITY);

		TablePotential marginalProb;
		marginalProb = joinProb.getNumVariables() > 0 ? DiscretePotentialOperations.marginalize(joinProb, variable) : joinProb; 
		this.addEdit(new AddPotentialEdit(probNet, marginalProb));

		List<Potential> utilityPotentials = probNet.getUtilityPotentials(variable);
		boolean thereAreUtilities = !utilityPotentials.isEmpty();
		if (thereAreUtilities) {
			utilityPotential = (GTablePotential<CEP>)utilityPotentials.get(0);
			Variable utilityVariable = utilityPotential.getUtilityVariable();
			addEdit(new RemovePotentialEdit(probNet, utilityPotential));

			// computes the new utility potential
			if (utilityPotential.getTableSize() > 1) {
				try {
					utilityPotential = CEPotentialOperation.multiplyAndMarginalize(utilityPotential, joinProb, variable);
					if (marginalProb.getNumVariables() > 0) {
						utilityPotential = CEPotentialOperation.divide(utilityPotential, marginalProb);
					}
				} catch (Exception e) {
					throw new NonProjectablePotentialException(e.getMessage(), e.getCause());
				}
			}
			utilityPotential.setPotentialRole(PotentialRole.UTILITY);
			utilityPotential.setUtilityVariable(utilityVariable);
			if (utilityPotential.getTableSize() == 1) { 
				globalUtility = utilityPotential;
				globalCEP = utilityPotential.elementTable.get(0);
			} else {
				this.addEdit(new AddPotentialEdit(probNet, utilityPotential));
			}
		}
	}

	/**
	 * @param probPotentials
	 * @return List of probPotentials. <code>List</code> of <code>Potential</code>
	 * @throws DoEditException 
	 * @throws PotentialOperationException
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 */
	protected List<TablePotential> getTablePotentialList(List<Potential> probPotentials) 
			throws NonProjectablePotentialException, WrongCriterionException {
		List<TablePotential> tablePotentialList = new ArrayList<TablePotential>(probPotentials.size());
		for (Potential potential : probPotentials) {
			if (potential instanceof TablePotential) {
				tablePotentialList.add((TablePotential)potential);
			} else {
				tablePotentialList.add(potential.getCPT());
			}
		}
		return tablePotentialList;
	}


}
