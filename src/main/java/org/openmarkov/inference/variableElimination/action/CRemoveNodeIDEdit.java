package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;

import org.apache.log4j.Logger;
import org.openmarkov.core.action.AddPotentialEdit;
import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.action.RemoveNodeEdit;
import org.openmarkov.core.action.RemoveSeveralPotentialsEdit;
import org.openmarkov.core.action.UsesVariable;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VarEliminationID;

public abstract class CRemoveNodeIDEdit extends CompoundPNEdit 
implements UsesVariable {
	
	protected Variable variableToDelete;
	
    protected VarEliminationID varEliminationID;
    
	protected TablePotential utilityTable;
	
	boolean isLastVariable;
    
	protected Logger logger;

	public CRemoveNodeIDEdit(ProbNet probNet, Variable variableToDelete, VarEliminationID varEliminationID, Class class1,boolean isLastVariable) {
		super(probNet);
		this.variableToDelete = variableToDelete;
		this.varEliminationID = varEliminationID;
		this.logger= Logger.getLogger(class1);
		this.isLastVariable = isLastVariable;
		// TODO Auto-generated constructor stub
	}

	@Override
	/** @return variableToDelete <code>Variable</code> */
	public Variable getVariable() {
		// TODO Auto-generated method stub
		return variableToDelete;
	}
	
	public void generateEdits() throws NotEnoughMemoryException {
		TablePotential normalizedProbPotential = null;
		
		ArrayList<Variable> variablesToKeep;
		// Gets all the potentials that depend on variableToDelete. 
		ArrayList<Potential> probPotentialsVariable = (ArrayList<Potential>)
			probNet.getProbPotentials(variableToDelete);
		ArrayList<Potential> utilityPotentialsVariable = (ArrayList<Potential>)
			probNet.getUtilityPotentials(variableToDelete);
		
		Potential utilityPotential = 
			calculateUtilityPotential(utilityPotentialsVariable);
		
		ArrayList<Potential> utilityPotentials = probNet.getPotentialsRole(PotentialRole.UTILITY);
		
		// Remove the variable from the graph:
		// 1. Remove chance potentials
		ProbNode nodeToDelete = probNet.getProbNode(variableToDelete);
		RemoveSeveralPotentialsEdit removeSeveralPotentials = 
			new RemoveSeveralPotentialsEdit(probNet, probPotentialsVariable);
		// 2. Remove utility potentials
		removeSeveralPotentials.addPotentials(utilityPotentialsVariable);
		edits.add(removeSeveralPotentials);
		// 3. Remove variable
		edits.add(new RemoveNodeEdit(probNet, nodeToDelete.getVariable()));
		
		try {
			// computes the new probability potentials
			TablePotential joinProb = 
				DiscretePotentialOperations.multiply(probPotentialsVariable);
			
				boolean isNullNewMarginalizedProbPotential = (joinProb == null);
				
				normalizedProbPotential = new TablePotential(new ArrayList<Variable>(),PotentialRole.CONDITIONAL_PROBABILITY);
			
				if (!isNullNewMarginalizedProbPotential){
					TablePotential newMarginalizedProbPotential = marginalizePotentials(variableToDelete,joinProb);
					//Add the new probability potential
					if (newMarginalizedProbPotential.getVariables().size()>0){
						if (!isLastVariable){
							edits.add(new AddPotentialEdit(probNet, newMarginalizedProbPotential));
						}
						//Normalize the potential for the computation with utility potentials
						normalizedProbPotential =
								(TablePotential) DiscretePotentialOperations
								.divide(joinProb, newMarginalizedProbPotential);
					}
					else{
						normalizedProbPotential = joinProb;
					}
				}
					
				
				//Add the new utility potential
				if (utilityPotential!=null){
					TablePotential newUtilityPotential;
									
					if (!isNullNewMarginalizedProbPotential){					
						//Multiply and marginalize
						newUtilityPotential = marginalizePotentials(variableToDelete,normalizedProbPotential,utilityPotential);
					}
					else{
						newUtilityPotential = marginalizePotentials(variableToDelete,utilityPotential);
					}
					
					newUtilityPotential.setUtilityVariable(utilityPotential.getUtilityVariable());
					
					if (!isLastVariable){
						//Add the new utility potential
						edits.add(new AddPotentialEdit(probNet,newUtilityPotential));
					}
					else{
						varEliminationID.setGlobalExpectedUtility(newUtilityPotential.values[0]);
					}
										
					//Update attribute utilityTables when a decision is removed
					updateUtilityTablesIfNecessary(normalizedProbPotential,utilityPotentials,!isNullNewMarginalizedProbPotential);
					
						
				}
				
		} catch (NotEnoughMemoryException e) {
			logger.fatal(e);
		}
		
	}
	
	protected abstract void updateUtilityTablesIfNecessary(TablePotential normalizedProbPotential, ArrayList<Potential> utilityPotentials, boolean isNullNewMarginalizedProbPotential);
	
	
	private TablePotential marginalizePotentials(
			Variable variableToDelete2, Potential... potentials) throws NotEnoughMemoryException{
		
		ArrayList<Potential> arrayListPotentials;
		arrayListPotentials = new ArrayList<Potential>();
		for (Potential auxPot:potentials){
			arrayListPotentials.add(auxPot);
		}
		return auxMarginalizePotentials(variableToDelete2,arrayListPotentials);
		
	}

	protected abstract TablePotential auxMarginalizePotentials(Variable variableToDelete2,
			ArrayList<Potential> arrayListPotentials) throws NotEnoughMemoryException;

	/** Adds <code>utilityPotentials</code> received.
	 * @param utilityPotentials <code>ArrayList</code> of 
	 *   <code>Potential</code>s.
	 * @return utilityPotential <code>Potential</code>. 
	 * @throws NotEnoughMemoryException */
	protected Potential calculateUtilityPotential(
			ArrayList<Potential> utilityPotentials) throws NotEnoughMemoryException {
		Potential utilityPotential = null;
		int numUtilityPotentials = utilityPotentials.size();
		if (numUtilityPotentials > 0) {
			if (numUtilityPotentials == 1) {
				utilityPotential = utilityPotentials.get(0);
			} else {
				utilityPotential = 
					DiscretePotentialOperations.sum(utilityPotentials);
			}
		}
		return utilityPotential;
	}



}
