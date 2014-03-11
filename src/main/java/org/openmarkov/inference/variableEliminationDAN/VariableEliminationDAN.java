/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableEliminationDAN;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.naming.Context;

import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;

/**
 * @author mluque
 *
 */

import org.openmarkov.core.model.network.State;

public class VariableEliminationDAN extends VariableElimination {
	
	
	private GSDAG gsdag;
	



	/**
	 * @param probNet
	 * @throws NotEvaluableNetworkException
	 * @throws ProbNodeNotFoundException 
	 * @throws NodeNotFoundException 
	 * @throws IncompatibleEvidenceException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 */
	public VariableEliminationDAN(ProbNet probNet)
			throws NotEvaluableNetworkException, ProbNodeNotFoundException, NodeNotFoundException, NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException {
		super(probNet);
		//super(symmetrizeNetwork(probNet));
		gsdag = new GSDAG(this.probNet);
	}
	
	private static ProbNet symmetrizeNetwork(ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException,
	IncompatibleEvidenceException, ProbNodeNotFoundException {
	    ProbNet newNet = new ProbNet(origNet.getNetworkType());
        newNet.setName(origNet.getName());
        // copy constraints
        int numConstraints = origNet.getConstraints().size();
        for (int i = 1; i < numConstraints; i++) {
            try {
                newNet.addConstraint(origNet.getConstraints().get(i), false);
            } catch (ConstraintViolationException e) {
                // Unreachable code because constraints are not tested in copy
            }
        }
        
        Map<Variable,State> dummyStates = new Hashtable<Variable,State>();
        List<ProbNode> origProbNodes = origNet.getProbNodes();
        // Adds variables and create corresponding nodes. Also add potentials
        List<Variable> origTopologicalOrder = ProbNetOperations.sortTopologically(origNet,origNet.getVariables());
        for (Variable origVariable:origTopologicalOrder){
			Map<Variable,Set<State>> contextTotalRestriction;
			ProbNode origProbNode = origNet.getProbNode(origVariable);
			//contextTotalRestriction = getParentsContextRestrictTotally(newNet,origNet,origVariable,dummyStates);
			TablePotential jointPotentialRestrictions = combineRestrictionsAndRevelationConditions(origProbNode,origNet);
			contextTotalRestriction = null;
			boolean requiresDegenerateTable = requiresDegenerateTable(contextTotalRestriction);
        	Variable newVariable = createNewVariable(origVariable,requiresDegenerateTable);
         	
         	NodeType nodeType = origProbNode.getNodeType();
         	if ((nodeType==NodeType.CHANCE)||(nodeType==NodeType.UTILITY)){
               		setNewProbOrUtilityPotential(nodeType,contextTotalRestriction,requiresDegenerateTable,origProbNode,origVariable,newVariable,origNet,newNet);
            }
         	else{//TODO DECISION
         		
         	}
         	//TablePotential origPotential = (TablePotential) origProbNode.getPotentials().get(0).tableProject(null, null);
         	//TablePotential newPotential;
        	
        }
		return newNet;
        	
        
        
		
	}
	
	private static TablePotential combineRestrictionsAndRevelationConditions(ProbNode origProbNode,
			ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException {
		
		List<TablePotential> restrictions = new ArrayList<>();
		
		Node node = origProbNode.getNode();
		for (Link link:origNet.getGraph().getLinks()){
			if (link.getNode2()==node){
				 if (link.hasRestrictions()){
					 restrictions.add((TablePotential) (link.getRestrictionsPotential()).tableProject(null, null));
				 }
				 if (link.hasRevealingConditions()){
					 restrictions.add(constructPotential(origProbNode,(ProbNode)link.getNode2().getObject(),link.getRevealingStates()));
				 }
			}
		}
		TablePotential product = DiscretePotentialOperations.multiply(restrictions);
		ArrayList<Variable> newOrderVariables = new ArrayList<Variable>();
		Variable origProbNodeVariable = origProbNode.getVariable();
		newOrderVariables.add(origProbNodeVariable);
		for (Variable var:product.getVariables()){
			if (var!=origProbNodeVariable){
				newOrderVariables.add(var);
			}
		}
		return DiscretePotentialOperations.reorder(product, newOrderVariables);
		
		
	}

	private static TablePotential constructPotential(ProbNode childNode, ProbNode parentNode,
			List<State> revealingStates) {
		List<Variable> variables;
		variables = new ArrayList<>();
		variables.add(childNode.getVariable());
		Variable parentVariable = parentNode.getVariable();
		variables.add(parentVariable);
		TablePotential newPotential = new TablePotential(variables,PotentialRole.CONDITIONAL_PROBABILITY);
		double []newValues;
		int numConfigurations = newPotential.getTableSize();
		
		newValues = new double[numConfigurations];
		
		for (int i=0;i<numConfigurations;i++){
			int [] conf = newPotential.getConfiguration(i);
			State[] parentVariableStates = parentVariable.getStates();
			newValues[i] = (revealingStates.contains(parentVariableStates[conf[1]]))?1:0;
		}
		newPotential.setValues(newValues);
		
		return newPotential;
	}

	private static TablePotential calculateJointPotentialIncomingRestrictions(ProbNet origNet,
			Variable origVariable) {
		// TODO Auto-generated method stub
		return null;
	}

	/**
	 * @param nodeType 
	 * @param contextTotalRestriction
	 * @param requiresDegenerateTable 
	 * @param origProbNode
	 * @param newVariable 
	 * @param origNet
	 * @param newNet
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 * @throws ProbNodeNotFoundException 
	 */
	private static void setNewProbOrUtilityPotential(
			NodeType nodeType, Map<Variable, Set<State>> contextTotalRestriction,
			boolean requiresDegenerateTable, ProbNode origProbNode, Variable origVariable,
			Variable newVariable, ProbNet origNet, ProbNet newNet) throws NonProjectablePotentialException, WrongCriterionException, ProbNodeNotFoundException {
		//Map<State,TablePotential> oldPotentials = new HashMap<>();
		TablePotential origPotential = (TablePotential) origProbNode.getPotentials().get(0).tableProject(null, null);
		List<Variable> newVariables = new ArrayList<>();
		double [] newValues;
		
		List<Variable> origVariables = origPotential.getVariables();
		
		for (Variable var:origVariables){
				newVariables.add(newNet.getVariable(var.getName()));
		}
		TablePotential newPotential = new TablePotential(newVariables, origPotential.getPotentialRole());
		double [] origValues = origPotential.values;
		if (requiresDegenerateTable){
			int indexDummyState = newVariable.getNumStates()-1;
			int numConfigurations = newPotential.getTableSize();
			
			newValues = new double[numConfigurations];
			int indexOrigVariable = 0;
			boolean isChance = nodeType == NodeType.CHANCE;
			if (isChance){
				indexOrigVariable = origVariables.indexOf(origVariable);
			}
			for (int i=0;i<numConfigurations;i++){
				double auxNewValue;
				int [] conf = newPotential.getConfiguration(i);
				boolean chanceValueIsDummy;
				chanceValueIsDummy = isChance&&conf[indexOrigVariable]==indexDummyState;
				
				if (areActiveTotalConstraintsOverChanceOrUtilityNode(contextTotalRestriction,newVariables,conf)){
					auxNewValue = chanceValueIsDummy?1.0:0.0;
				}
				else{
					auxNewValue =  chanceValueIsDummy?0.0:origValues[origPotential.getPosition(conf)];
				}
				newValues[i] = auxNewValue;
			}
		}
		else{
			newValues = origValues;
		}
			
		newPotential.setValues(newValues);
		
	}

	/**
	 * @param contextTotalRestriction
	 * @param newVariables
	 * @param conf
	 * @return
	 */
	private static boolean areActiveTotalConstraintsOverChanceOrUtilityNode(
			Map<Variable, Set<State>> contextTotalRestriction,
			List<Variable> variables, int[] conf) {
		boolean areActive = false;
		
		for (int i=0;i<variables.size()&&!areActive;i++){
			Variable var = variables.get(i);
			if (contextTotalRestriction.containsKey(var)){
				areActive = contextTotalRestriction.get(var).contains(var.getStates()[conf[variables.indexOf(var)]]);
			}
		}
		
		return areActive;
	}

	/**
	 * @param requiresDenerateTable 
	 * @param origVariable 
	 * @return
	 */
	private static Variable createNewVariable(Variable origVariable, boolean requiresDegenerateTable) {
		State [] newStates;
    	State [] origStates;
    	Variable newVariable;
    	origStates = origVariable.getStates();
    	if ((origVariable.getVariableType()==VariableType.NUMERIC)||!requiresDegenerateTable){
    		newVariable = new Variable(origVariable);
    	}
    	else{
	    	int origStatesLength = origStates.length;
	    	int lengthNewStates = origStatesLength+1;
	    	newStates = new State[lengthNewStates];
	    	copyStatesFromTo(origStates,newStates);
	    	newVariable = new Variable(origVariable);
	    	if (requiresDegenerateTable){
				String nameDummyState = null;
				try {
					nameDummyState = obtainNameDummyState(newVariable, origStatesLength);
				} catch (InvalidStateException e) {
					e.printStackTrace();
				}
				newStates[lengthNewStates-1] = new State(nameDummyState);
			}				
	    	newVariable.setStates(newStates);
    	}
    	return newVariable;
	}

	/**
	 * @param origStates
	 * @param newStates
	 */
	private static void copyStatesFromTo(State[] origStates, State[] newStates) {
		for (int i=0;i<origStates.length;i++){
			newStates[i] = origStates[i];
		}		
	}

	/**
	 * @param contextTotalRestriction
	 * @return
	 */
	private static boolean requiresDegenerateTable(
			Map<Variable, Set<State>> contextTotalRestriction) {
		return contextTotalRestriction.size()>0;
	}

	private static Map<Variable,Set<State>> getParentsContextRestrictTotally(ProbNet newNet,ProbNet origNet,Variable origVariable, Map<Variable,State> dummyStates) throws ProbNodeNotFoundException{
	
		Map<Variable, Set<State>> context = new Hashtable<Variable,Set<State>>();
		Node nodeOrigVariable = origNet.getProbNode(origVariable).getNode();
		List<Node> parentsOrigVariable = nodeOrigVariable.getParents();
		for (Node parentNodeOrigVariable:parentsOrigVariable){
			Link link = origNet.getGraph().getLink(parentNodeOrigVariable, nodeOrigVariable,true);
			Set<State> statesTotalRestriction = link.getStatesRestrictTotally();
			Variable parentNewVariable;
			parentNewVariable = newNet.getVariable(((ProbNode)parentNodeOrigVariable.getObject()).getVariable().getName());
			State auxDummy = dummyStates.get(parentNewVariable);
			if (auxDummy!=null){
				statesTotalRestriction.add(auxDummy);
			}
			if (statesTotalRestriction.size()>0){
				context.put(parentNewVariable, statesTotalRestriction);
			}
		}
		return context;
	}

	
	//TODO Implement that a chance variable disappears if any of its ascendents disappear, while that a decision
	//node is alive if any of its incoming paths is alive. 
/*	private static ProbNet auxSymmetrizeNetwork(ProbNet probNet) throws NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException {
		ProbNet newNet;
		Map<Variable,State> dummyStates;
		newNet = probNet.copy();
		newNet = new ProbNet();
		
		for (Link link:probNet.getGraph().getLinks())
		{
			Set<State> statesTotalRestriction = link.getStatesRestrictTotally();
			
			if (statesTotalRestriction.size()>0)
			{
				Variable variableA =  ((ProbNode)link.getNode2().getObject()).getVariable();
				
				ProbNode probNodeB = ((ProbNode)link.getNode2().getObject());
				Variable variableB = probNodeB.getVariable();
				
				int numStatesB = variableB.getNumStates();
				State[] newStatesB = new State[numStatesB+1];
				for (int i=0;i<numStatesB;i++){
					State[] oldStatesB = variableB.getStates();
					newStatesB[i] = oldStatesB[i];
				}
				String nameDummyStateB = null;
				try {
					nameDummyStateB = obtainNameDummyStateB(variableA, variableB, numStatesB);
				} catch (InvalidStateException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				int indexDummyState = numStatesB;
				//The dummy state is added to the end of the list of states of B
				newStatesB[numStatesB] = new State(nameDummyStateB);
				
				TablePotential oldProbPotential = (TablePotential) probNodeB.getPotentials().get(0).tableProject(null, null);
				double[] newValuesProbPotential = degeneratePotential(statesTotalRestriction,oldProbPotential,variableA,variableB,newStatesB);
			
				
				TablePotential oldRestrictionPotential = (TablePotential) link.getRestrictionsPotential().tableProject(null, null);
				double[] newValuesRestrictionPotential = degeneratePotential(statesTotalRestriction,oldRestrictionPotential,variableA,variableB,newStatesB);
				
				variableB.setStates(newStatesB);
				TablePotential newProbPotential = new TablePotential(oldProbPotential.getVariables(),oldProbPotential.getPotentialRole(),newValuesProbPotential);
				//TablePotential 
			//	(TablePotential) probNodeB.getPotentials().set(0,
				
				
				
			}
		}
		return null;
	}
*/
	private static String obtainNameDummyState(Variable variable, int numStatesB)
			throws InvalidStateException {
		String prefixCandidateName = "dummyState"+ variable.getName();
		boolean isValidName = false;
		String candidateName = prefixCandidateName;
		int i = 0;
		while (!isValidName){
			int indexCandidateName = variable.getStateIndex(candidateName);
			isValidName = !((indexCandidateName>=0)&&(indexCandidateName<numStatesB));
			if (!isValidName){
				candidateName = prefixCandidateName + i;
				i = i + 1;
			}
		}
		return candidateName;
	}
		
		
		
		
		/**
		 * @param statesTotalRestriction
		 * @param oldPotential
		 * @param variableA
		 * @param variableB 
		 * @param newStatesB 
		 * @param indexDummyState2 
		 * @return A new values degenerated from the original potential. The output is prepared to be set as field values in a
		 * TablePotential with the variables in the same order than the original one.
		 * We assume the dummy state will be the last one in variableB.
		 */
		private static double[] degenerateProbOrUtilityPotential(Set<State> statesTotalRestriction,TablePotential oldPotential,Variable variableA, Variable variableB, State[] newStatesB){
			Map<State,TablePotential> oldPotentials = new HashMap<>();
			List<Variable> newVariables = new ArrayList<>();
			
			Variable newVariableB = new Variable(variableB.getName(),newStatesB);
			
			List<Variable> oldVariables = oldPotential.getVariables();
			
			for (Variable var:oldVariables){
					newVariables.add((var!=variableB)?var:newVariableB);
			}
			
			Set<Integer> indexesStatesTotalRestriction=new HashSet<>();
			
			for (State state:statesTotalRestriction){
				indexesStatesTotalRestriction.add(variableA.getStateIndex(state));
			}		
				
			TablePotential newPotential = new TablePotential(newVariables, oldPotential.getPotentialRole());
			int indexDummyState = newStatesB.length-1;
			
			int numConfigurations = newPotential.getTableSize();
			double [] oldValues = oldPotential.values;
			double [] newValues = new double[numConfigurations];
			int indexVariableA = oldVariables.indexOf(variableA);
			int indexVariableB = oldVariables.indexOf(variableB);
			for (int i=0;i<numConfigurations;i++){
				double auxNewValue;
				int [] conf = newPotential.getConfiguration(i);
				boolean valueBIsDummy = conf[indexVariableB]==indexDummyState;
				if (indexesStatesTotalRestriction.contains(conf[indexVariableA])){
					auxNewValue = valueBIsDummy?1.0:0.0;
				}
				else{
					auxNewValue =  valueBIsDummy?0.0:oldValues[oldPotential.getPosition(conf)];
				}
				newValues[i] = auxNewValue;
			}
				
			return newValues;
		}

	@Override
	protected ProbNet constructCooperPolicyNetwork(ProbNet network, InferencePurpose purpose,
			List<Variable> informationalPredecessors, List<Variable> utilityVariables) {
		return null;
	}
	
	@Override
	protected TablePotential performInference(ProbNet network, InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence) throws UnexpectedInferenceException,
			IncompatibleEvidenceException {
		MarkovDecisionNetwork markovNetworkInference = null;
		ProbNet prunedProbNet = null;
		List<TablePotential> projectedTablePotentials;
		TablePotential posteriorProbOrUtil = null;
		List<TablePotential> constantPotentials;

		prunedProbNet = network;

		try {
			projectedTablePotentials = prunedProbNet.tableProjectPotentials(evidence);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			throw new IncompatibleEvidenceException("Unexpected inference exception :"
					+ e1.getMessage());
		}

		// Remove constant potentials
		constantPotentials = removeConstantPotentials(projectedTablePotentials, purpose);
		
		// Build equivalent Markov network by projecting the potentials of the ProbNet according to the evidence 
		try {
			markovNetworkInference = new MarkovDecisionNetwork(prunedProbNet, projectedTablePotentials,true);
		} catch (WrongGraphStructureException e) {
			throw new UnexpectedInferenceException(e.getMessage());
		}
		GSDAGNode sink = (GSDAGNode) gsdag.sink;
		
		sink.setPotentials(markovNetworkInference);
		
		performInferenceInGSDAGNode(sink, purpose,queryVariables,evidence, constantPotentials);
			
		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose,markovNetworkInference,((GSDAGNode) gsdag.root).getPosteriorUtility(),constantPotentials,queryVariables);
		
		return posteriorProbOrUtil;
		
	}
	
	
	/**
	 * This method has been designed to be used in both states: PRERESOLUTION
	 * and POSTRESOLUTION. It implements the basic variable elimination scheme.
	 * In PRESOLUTION state it computes the optimized policies and the global
	 * utility. In POSTRESOLUTION state it calculates the posterior
	 * probabilities and utilities.
	 * 
	 * @param network
	 * @param constantPotentials 
	 * @throws WrongCriterionException
	 */
	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode,InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence, List<TablePotential> constantPotentials)
			throws UnexpectedInferenceException, IncompatibleEvidenceException {
		
		switch (gsdagNode.type) {
		case BRANCH:
			gsdagNode.setEvaluated(collectResultPotentialsFromChildren());
			break;
		case CHANCE:
		case DECISION:
			List<Variable> variablesToEliminate = new ArrayList<Variable>();
			// Build list of variables to eliminate
			for (ProbNode probNode : gsdagNode.getProbNodes()) {
				variablesToEliminate.add(probNode.getVariable());
			}
		
			variablesToEliminate.removeAll(queryVariables);
		
			MarkovDecisionNetwork potentials = gsdagNode.getPotentials();
			gsdagNode.setPosteriorUtility(performVariableEliminationScheme(purpose, queryVariables, evidence,
				constantPotentials, conditioningVariables, variablesToEliminate, potentials));
			gsdagNode.setEvaluated(true);
		}
		
		for(SkeletonNode parent:gsdagNode.getParents()){
			GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
			gsdagNodeParent.setPotentials((MarkovDecisionNetwork) gsdagNode.getPotentials().copy());
			performInferenceInGSDAGNode(gsdagNodeParent,purpose,queryVariables,evidence,constantPotentials);
		}
			
	}

	private boolean collectResultPotentialsFromChildren() {
		return false;
	}


}
