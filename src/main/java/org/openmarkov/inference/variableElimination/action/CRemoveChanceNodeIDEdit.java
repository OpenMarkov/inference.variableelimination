/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.apache.log4j.Logger;
import org.openmarkov.core.action.AddPotentialEdit;
import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.action.RemoveNodeEdit;
import org.openmarkov.core.action.RemoveSeveralPotentialsEdit;
import org.openmarkov.core.action.UsesVariable;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VarEliminationID;


@SuppressWarnings("serial")
/** Removes a chance node in an Influence Diagram performing this steps:<ol>
 * <li>Gets all the potentials that depends on <code>variableToDelete</code>.
 * <li>Gets all the utility potentials that depends on 
 *   <code>variableToDelete</code>. 
 * <li>Computes the new probability potential
 * <li>Computes the new utility potential
 * <li>Adds new potentials to the network
 * </ol> */
public class CRemoveChanceNodeIDEdit extends CRemoveNodeIDEdit {



	private double maxExpectedUtility;
	

	
	public CRemoveChanceNodeIDEdit(ProbNet probNet, 
			Variable variableToDelete, VarEliminationID varEliminationID,boolean isLastVariable) {
		super(probNet,variableToDelete,varEliminationID,CRemoveChanceNodeIDEdit.class,isLastVariable);
	
	}

/*	@SuppressWarnings("unchecked")
	@Override
	public void generateEdits() throws NotEnoughMemoryException {
				
		
		
			// computes the new utility
			if (utilityPotential != null) {
				ArrayList<Potential> probAndUtility =new ArrayList<Potential>();
				//probAndUtility.add(marginalizedPotential); // normalizedProb?
				probAndUtility.add(normalizedProb); 
				probAndUtility.add(utilityPotential);
				TablePotential newUtility =
					(TablePotential) DiscretePotentialOperations
					.multiplyAndMarginalize(probAndUtility, variableToDelete);

				// adds the new potentials to the network
				//if (newUtility.getTableSize() > 1) {
				if (newUtility.getTableSize() > 0) {
					newUtility.setUtilityVariable(newUtility.getVariable(0));
					if (marginalizedPotential.getTableSize() > 1){
						edits.add(new AddPotentialEdit(
								probNet, marginalizedPotential));
					}
					edits.add(new AddPotentialEdit(probNet, newUtility));
				} else { // the end
					maxExpectedUtility = newUtility.values[newUtility.getInitialPosition()];
    				varEliminationID.setGlobalExpectedUtility(maxExpectedUtility);
				}
			} else {
				
			}

		} 
	}
	*/
	
	@Override
	protected Potential calculateUtilityPotential(
			ArrayList<Potential> utilityPotentials)
			throws NotEnoughMemoryException {
		// TODO Auto-generated method stub
		return super.calculateUtilityPotential(utilityPotentials);
	}

	/** @return <code>String</code> */
	public String toString() {
		return new String("CRemoveNodeChanceNodeIDEdit: " +	variableToDelete);
	}

	@Override
	protected TablePotential auxMarginalizePotentials(
			Variable variableToDelete2, ArrayList<Potential> arrayListPotentials) throws NotEnoughMemoryException {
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



	@Override
	protected void updateUtilityTablesIfNecessary(
			TablePotential normalizedProbPotential,
			ArrayList<Potential> utilityPotentials,
			boolean isNullNewMarginalizedProbPotential) {
		// TODO Auto-generated method stub
		
	}


}
