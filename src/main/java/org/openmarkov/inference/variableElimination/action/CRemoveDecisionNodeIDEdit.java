/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableElimination.action;

import java.awt.Choice;
import java.util.ArrayList;
import java.util.HashMap;
import org.apache.log4j.Logger;
import org.openmarkov.core.action.AddPotentialEdit;
import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.action.UsesVariable;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.StrategyUtilities;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VarEliminationID;


@SuppressWarnings("serial")
/** Removes a utility node in an Influence Diagram performing this steps:<ol>
 * <li>Gets all the potentials that depends on <code>variableToDelete</code>.
 * <li>Gets all the utility potentials that depends on 
 *   <code>variableToDelete</code>. 
 * <li>Computes the new probability potential
 * <li>Computes the new utility potential
 * <li>Adds new potentials to the network
 * </ol> */
public class CRemoveDecisionNodeIDEdit extends CRemoveNodeIDEdit {


	
	//private ArrayList<Potential> utilitiesHistory;
	
    private VarEliminationID varEliminationID;
	
	private Logger logger;
	
	public CRemoveDecisionNodeIDEdit(ProbNet probNet, 
			Variable variableToDelete, 
			VarEliminationID varEliminationID,boolean isLastVariable) {
		super(probNet,variableToDelete,varEliminationID,CRemoveDecisionNodeIDEdit.class,isLastVariable);
		this.variableToDelete = variableToDelete;
		//this.utilitiesHistory = utilitiesHistory;
		this.varEliminationID = varEliminationID;
		this.logger= Logger.getLogger(CRemoveDecisionNodeIDEdit.class);
	}
/*
	@SuppressWarnings("unchecked")
	@Override
	public void generateEdits() {
		
					
			// computes the new utility
			if (utilityPotential != null) {
				Object[] utilityAndPolicyPotentials =DiscretePotentialOperations
					.maximize(utilityPotential, variableToDelete);
	
				TablePotential newUtility = 
					(TablePotential)utilityAndPolicyPotentials[0];
				utilityTables.assignUtilityTable(variableToDelete, (TablePotential) globalUtilityTable); 
				// adds the new potentials to the probNet
				if (newUtility.getTableSize() > 1) { 
					edits.add(new AddPotentialEdit(probNet,newUtility));
					if (newChancePotential.getNumVariables() > 0) {
						edits.add(new AddPotentialEdit(probNet,newChancePotential));
					}
				} else { // the end
					varEliminationID.setGlobalExpectedUtility(
						newUtility.values[newUtility.getInitialPosition()]);
				}
			} 
			
		} catch (NotEnoughMemoryException e) {
			logger.fatal(e);
		}
	}
	*/

	protected TablePotential auxMarginalizePotentials(Variable variableToDelete2,
			ArrayList<Potential> arrayListPotentials) throws NotEnoughMemoryException {	
		
		
		Object[] newPotentials = DiscretePotentialOperations
			    .multiplyAndMaximize(arrayListPotentials, variableToDelete);
			TablePotential newPotential = 
				(TablePotential)newPotentials[0];
		if (isThereAUtilityPotential(arrayListPotentials)){
			newPotential.setPotentialRole(PotentialRole.UTILITY);
		}
		return newPotential;
	
	}

	
	private boolean isThereAUtilityPotential(
			ArrayList<Potential> arrayListPotentials) {
		boolean isThere = false;
		for (int i=0;(i<arrayListPotentials.size())&&!isThere;i++){
			isThere = arrayListPotentials.get(i).getPotentialRole()==PotentialRole.UTILITY;
		}
		return isThere;
	}

	
	/** @return <code>String</code> */
	public String toString() {
		return new String("CRemoveDecisionNodeIDEdit: " + variableToDelete);
	}

	@Override
	protected void updateUtilityTablesIfNecessary(
			TablePotential normalizedProbPotential,
			ArrayList<Potential> utilityPotentials,
			boolean hasToUseNormalizedProbPotential) {
		ArrayList<Potential> potentials;
		
		
		Potential sumUtilityPotentials = null;
		try {
			sumUtilityPotentials = this.calculateUtilityPotential(utilityPotentials);
		} catch (NotEnoughMemoryException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		if (hasToUseNormalizedProbPotential){
			potentials = new ArrayList<Potential>();
			potentials.add(sumUtilityPotentials);
			potentials.add(normalizedProbPotential);
			try {
				utilityTable = DiscretePotentialOperations.multiply(potentials);
			} catch (NotEnoughMemoryException e) {
			
				e.printStackTrace();
			}
		}
		else{
			utilityTable = (TablePotential) sumUtilityPotentials;
		}
		
		utilityTable.setPotentialRole(PotentialRole.UTILITY);		
		
		varEliminationID.assignUtilityTable(variableToDelete, utilityTable); 
		
	}


}
