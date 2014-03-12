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
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;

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
			throws NotEvaluableNetworkException, NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException, ProbNodeNotFoundException {
		//super(probNet);
		super(symmetrizeNetwork(probNet));
		try {
			gsdag = new GSDAG(this.probNet);
		} catch (NodeNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		SkeletonTest.saveToFile(gsdag.toStringForGraphviz(),"/home/manolo/gsdag.dot");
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
        List<Variable> variablesToOrder = getChanceDecisionAndOrdinaryUtilityVariables(origNet);        
        List<Variable> origTopologicalOrder = ProbNetOperations.sortTopologically(origNet,variablesToOrder);
        for (Variable origVariable:origTopologicalOrder){
			ProbNode origProbNode = origNet.getProbNode(origVariable);
			TablePotential jointProbNodePotential = null;
			NodeType nodeType = origProbNode.getNodeType();
			boolean isChanceOrUtility = (nodeType==NodeType.CHANCE)||(nodeType==NodeType.UTILITY);
			boolean hasAParentDummy = hasAParentDummyState(origProbNode,dummyStates,newNet);
			boolean requiresDummy = false;
			if (isChanceOrUtility){
				jointProbNodePotential = combineRestrictionsRevelationConditionsAndPotential(origProbNode,origNet);
				requiresDummy = requiresDummyState(origProbNode,hasAParentDummy, dummyStates,jointProbNodePotential,newNet);
			}
			
			
        	Variable newVariable = createNewVariable(origVariable,requiresDummy);
           	
         	
         	//ProbNode newProbNode = new ProbNode(newNet,newVariable,nodeType);
         	newNet.addProbNode(newVariable,nodeType);
         	ProbNode newProbNode = newNet.getProbNode(newVariable);
         	addLinksFromParents(newProbNode,newNet,origProbNode,origNet);
         	
         	
			if (isChanceOrUtility){
               		TablePotential newPotential = obtainNewProbOrUtilityPotential(nodeType,jointProbNodePotential,requiresDummy,hasAParentDummy,origProbNode,origVariable,newProbNode,origNet,newNet,dummyStates);
               		if (nodeType == NodeType.CHANCE){
               			normalizeOrImposeProbabilityOneInDummyIfNecessary(newPotential,newVariable);
               			newProbNode.setAlwaysObserved(origProbNode.isAlwaysObserved());
               		}
               		newProbNode.setPotential(newPotential);
               		if (nodeType == NodeType.UTILITY){
            			newPotential.setUtilityVariable(newVariable);
            		}
            }
         	else{//TODO DECISION
         		
         	}
         	//TablePotential origPotential = (TablePotential) origProbNode.getPotentials().get(0).tableProject(null, null);
         	//TablePotential newPotential;
        	
        }
		return newNet;
		
	}
	
	/**
	 * @param newPotential
	 * @param newVariable 
	 */
	private static void normalizeOrImposeProbabilityOneInDummyIfNecessary(
			TablePotential newPotential, Variable newVariable) {
		double[] values = newPotential.values;
		
		int numStates = newVariable.getNumStates();
		
		for (int i=0;i<values.length;i=i+numStates)
		{
			double sum = sum(values,i,numStates);
			if (areEqualDouble(sum,0.0))
			{
				values[i+numStates-1]=1.0;
			}
			else if (!areEqualDouble(sum,1.0))
			{
					for (int j=i;j<i+numStates;j++)
					{
						values[j] = values[j] / sum;
					}
			}
		}
	}
	
	
	private static boolean areEqualDouble(double x,double y){
		return  Math.abs(x-y)<DiscretePotentialOperations.maxRoundErrorAllowed;
	}

	/**
	 * @param values
	 * @param i
	 * @param numStates
	 */
	private static void normalize(double[] values, int i, int numStates) {
		// TODO Auto-generated method stub
		
	}

	/**
	 * @param origNet
	 * @return
	 */
	private static List<Variable> getChanceDecisionAndOrdinaryUtilityVariables(
			ProbNet origNet) {
		List<Variable> variables;
		
		variables = new ArrayList<>();
		for (Variable var:origNet.getVariables()){
			ProbNode varProbNode = origNet.getProbNode(var);
			NodeType nodeType = varProbNode.getNodeType();
			boolean add = (nodeType==NodeType.CHANCE||(nodeType==NodeType.DECISION));
			List<Node> parents = varProbNode.getNode().getParents();
			add = add || (parents.size()==0)||(((ProbNode)parents.get(0).getObject()).getNodeType()!=NodeType.UTILITY);
			if (add){
				variables.add(var);
			}
		}
		return variables;
	}

	/**
	 * @param newProbNode
	 * @param newNet
	 * @param origProbNode
	 * @param origNet
	 * @throws ProbNodeNotFoundException 
	 */
	private static void addLinksFromParents(ProbNode newProbNode,
			ProbNet newNet, ProbNode origProbNode, ProbNet origNet) throws ProbNodeNotFoundException {
		
		Node origNode = origProbNode.getNode();
		List<Node> origParents = origNode.getParents();
		Node newNode = newProbNode.getNode();
		Graph origGraph = origNet.getGraph();
		Graph newGraph = newNet.getGraph();
		Variable newVariable = newProbNode.getVariable();
		
		for (Node origParent:origParents){
			ProbNode newParentProbNode = newNet.getProbNode(getVariable(origParent).getName());
			newNet.addLink(newParentProbNode,newProbNode,true);
			Link origLink = origGraph.getLink(origParent,origNode, true);
			if (origLink.hasRevealingConditions()){
				boolean linkFound = false;
				List<Link> newNetLinks = newNet.getGraph().getLinks();
				for (int i=0;i<newNetLinks.size()&&!linkFound;i++){
					Link auxLink = newNetLinks.get(i);
					if ((auxLink.getNode1()==newParentProbNode.getNode())&&(auxLink.getNode2()==newNode)){
						//Link newLink = newGraph.getLink(newParentProbNode.getNode(), newNode, true);
						auxLink.setRevealingStates(Arrays.asList(newVariable.getStates()));
						linkFound = true;
					}
				}
			}
		}
	}
	
	
	private static Variable getVariable(Node node){
		return getProbNode(node).getVariable();
	}
	
	
	private static ProbNode getProbNode(Node node){
		return (ProbNode)node.getObject();
	}

	/**
	 * @param origProbNode
	 * @param dummyStates
	 * @param jointProbNodePotential
	 * @param newNet 
	 * @return
	 * @throws ProbNodeNotFoundException 
	 */
	private static boolean requiresDummyState(ProbNode origProbNode,boolean hasAParentDummy,
			Map<Variable, State> dummyStates,
			TablePotential jointProbNodePotential, ProbNet newNet) throws ProbNodeNotFoundException {
		boolean requiresDummy = false;
		
		if (origProbNode.getNodeType()==NodeType.CHANCE)
		{
			requiresDummy = hasAParentDummy;
			
			if (!requiresDummy)
			{
			//Check if there is a zero column
				int numStatesOrigVariable = origProbNode.getVariable().getNumStates();
				double []values = jointProbNodePotential.getValues();
				for (int i=0;(i<values.length)&&!requiresDummy;i=i+numStatesOrigVariable){
					requiresDummy = haveZeroMass(values,i,numStatesOrigVariable);
				}
			}			
		}
		else{
			requiresDummy = false;
		}
		return requiresDummy;
	}
	
	
	private static boolean hasAParentDummyState(ProbNode origProbNode, Map<Variable, State> dummyStates, ProbNet newNet) throws ProbNodeNotFoundException{
		boolean hasAParentDummyState = false;
		// It requires dummy if a parent has dummy
					List<Node> parents = origProbNode.getNode().getParents();
					for (int i=0;(i<parents.size())&&!hasAParentDummyState;i++)
					{
						ProbNode probNodeParent = getProbNode(parents.get(i));
						Variable probNodeParentVariable = probNodeParent.getVariable();
						Variable newParentVariable = newNet.getVariable(probNodeParentVariable.getName());
						hasAParentDummyState = dummyStates.containsKey(newParentVariable);
					}
					return hasAParentDummyState;
	}

	/**
	 * @param values
	 * @param i
	 * @param numStatesOrigVariable
	 * @return
	 */
	private static boolean haveZeroMass(double[] values, int basePosition,
			int numValuesToCheck) {
		return isSumEqualToX(0.0,values,basePosition,numValuesToCheck);
	}
	
	
	private static double sum(double[] values, int basePosition,
			int numValuesToCheck){
		double sum = 0.0;
		
		int limit = basePosition + numValuesToCheck;
		for (int i=basePosition;i<limit;i++)
		{
			sum = sum + values[i];
		}
		return sum;
	}
	
	/**
	 * @param values
	 * @param i
	 * @param numStatesOrigVariable
	 * @return
	 */
	private static boolean isSumEqualToX(double x,double[] values, int basePosition,
			int numValuesToCheck) {
		double sum = 0.0;
		
		int limit = basePosition + numValuesToCheck;
		for (int i=basePosition;i<limit;i++)
		{
			sum = sum + values[i];
		}
		return Math.abs(sum-x)<DiscretePotentialOperations.maxRoundErrorAllowed;
	}
	

	private static TablePotential combineRestrictionsRevelationConditionsAndPotential(ProbNode origProbNode,
			ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException {
		
		List<TablePotential> allProbNodePotentials = new ArrayList<>();
		
		TablePotential origProbOrUtilityPotential = (TablePotential) (origProbNode.getPotentials().get(0).tableProject(null, null)).get(0);
		
		allProbNodePotentials.add(origProbOrUtilityPotential);
		
		Node node = origProbNode.getNode();
		for (Link link:origNet.getGraph().getLinks()){
			Node linkNode2 = link.getNode2();
			if (linkNode2==node){
				 if (link.hasRestrictions()){
					 allProbNodePotentials.add((TablePotential) ((link.getRestrictionsPotential()).tableProject(null, null)).get(0));
				 }
				 if (link.hasRevealingConditions()){
					 allProbNodePotentials.add(constructPotentialFromRevelationArc(origProbNode,getProbNode(link.getNode1()),link.getRevealingStates()));
				 }
			}
		}
		TablePotential product = DiscretePotentialOperations.multiply(allProbNodePotentials);
		
		TablePotential newPotential;
		if (origProbNode.getNodeType()==NodeType.CHANCE){
		ArrayList<Variable> newOrderVariables = new ArrayList<Variable>();
		Variable origProbNodeVariable = origProbNode.getVariable();
		newOrderVariables.add(origProbNodeVariable);
		for (Variable var:product.getVariables()){
			if (var!=origProbNodeVariable){
				newOrderVariables.add(var);
			}
		}
		newPotential = DiscretePotentialOperations.reorder(product, newOrderVariables);
		}
		else{
			newPotential = product;
		}
		return newPotential;
		
		
		
	}

	private static TablePotential constructPotentialFromRevelationArc(ProbNode childNode, ProbNode parentNode,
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


	/**
	 * @param nodeType 
	 * @param jointProbNodePotential
	 * @param requiresDegenerateTable 
	 * @param origProbNode
	 * @param newProbNode 
	 * @param origNet
	 * @param newNet
	 * @param dummyStates 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 * @throws ProbNodeNotFoundException 
	 */
	private static TablePotential obtainNewProbOrUtilityPotential(
			NodeType nodeType, TablePotential jointProbNodePotential,
			boolean requiresDummy,boolean hasAParentDummy, ProbNode origProbNode, Variable origVariable,
			ProbNode newProbNode, ProbNet origNet, ProbNet newNet, Map<Variable, State> dummyStates) throws NonProjectablePotentialException, WrongCriterionException, ProbNodeNotFoundException {
		//Map<State,TablePotential> oldPotentials = new HashMap<>();
		TablePotential origPotential = (TablePotential) (origProbNode.getPotentials().get(0).tableProject(null, null)).get(0);
		List<Variable> newVariables = new ArrayList<>();
		double [] newValues;
		
		List<Variable> origVariables = origPotential.getVariables();
		
		for (Variable var:origVariables){
				newVariables.add(newNet.getVariable(var.getName()));
		}
		
		TablePotential newPotential = new TablePotential(newVariables, origPotential.getPotentialRole());
		double [] origValues = origPotential.values;
		boolean requiresDegenerateTable = requiresDummy || hasAParentDummy;
		if (requiresDegenerateTable){
			int indexDummyState = newProbNode.getVariable().getNumStates()-1;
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
				
				if (isAParentTakingDummyValue(newVariables,dummyStates,conf)){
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
		newPotential.setPotentialRole(origPotential.getPotentialRole());
		
		return newPotential;
	}

	/**
	 * @param newVariables
	 * @param dummyStates
	 * @param conf
	 * @return
	 */
	private static boolean isAParentTakingDummyValue(
			List<Variable> newVariables, Map<Variable, State> dummyStates,
			int[] conf) {
		
		boolean isTakingDummy = false;
		
		for (int i=0;(i<newVariables.size())&&!isTakingDummy;i++){
			Variable var = newVariables .get(i);
			isTakingDummy = dummyStates.containsKey(var)&&
					var.getStates()[conf[newVariables.indexOf(var)]]==dummyStates.get(var);
			
		}
		
		return isTakingDummy;
	}

	/**
	 * @param requiresDenerateTable 
	 * @param origVariable 
	 * @return
	 */
	private static Variable createNewVariable(Variable origVariable, boolean requiresDummy) {
		State [] newStates;
    	State [] origStates;
    	Variable newVariable;
    	origStates = origVariable.getStates();
    	if (!requiresDummy)
    	{
    		newVariable = new Variable(origVariable);
    	}
    	else
    	{
	    	int origStatesLength = origStates.length;
	    	int lengthNewStates = origStatesLength+1;
	    	newStates = new State[lengthNewStates];
	    	copyStatesFromTo(origStates,newStates);
	    	newVariable = new Variable(origVariable);
	    	String nameDummyState = null;
			nameDummyState = obtainNameDummyState(newVariable, origStatesLength);
			newStates[lengthNewStates-1] = new State(nameDummyState);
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



	private static Map<Variable,Set<State>> getParentsContextRestrictTotally(ProbNet newNet,ProbNet origNet,Variable origVariable, Map<Variable,State> dummyStates) throws ProbNodeNotFoundException{
	
		Map<Variable, Set<State>> context = new Hashtable<Variable,Set<State>>();
		Node nodeOrigVariable = origNet.getProbNode(origVariable).getNode();
		List<Node> parentsOrigVariable = nodeOrigVariable.getParents();
		for (Node parentNodeOrigVariable:parentsOrigVariable){
			Link link = origNet.getGraph().getLink(parentNodeOrigVariable, nodeOrigVariable,true);
			Set<State> statesTotalRestriction = link.getStatesRestrictTotally();
			Variable parentNewVariable;
			parentNewVariable = newNet.getVariable(getVariable(parentNodeOrigVariable).getName());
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
	private static String obtainNameDummyState(Variable variable, int numStatesB) {
		String prefixCandidateName = "dummyState"+ variable.getName();
		boolean isValidName = false;
		String candidateName = prefixCandidateName;
		int i = 0;
		while (!isValidName){
			int indexCandidateName;
			try {
				indexCandidateName = variable.getStateIndex(candidateName);
			} catch (InvalidStateException e) {
				isValidName = true;
			}
			//isValidName = !((indexCandidateName>=0)&&(indexCandidateName<numStatesB));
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
		return network;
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
			
		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose, ((GSDAGNode) gsdag.root).getPotentials(),((GSDAGNode) gsdag.root).getPosteriorUtility(),constantPotentials,queryVariables);
		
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
	 * @throws WrongGraphStructureException 
	 * @throws WrongCriterionException
	 */
	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode,InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence, List<TablePotential> constantPotentials)
			throws UnexpectedInferenceException, IncompatibleEvidenceException {
		
		switch (gsdagNode.type) {
		case BRANCH:
			boolean areAllChildrenEvaluated = gsdagNode.areAllChildrenEvaluated();
			if (areAllChildrenEvaluated){
				combineResultPotentialsFromChildren(gsdagNode);
			}
			gsdagNode.setEvaluated(areAllChildrenEvaluated);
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
			potentials.resetPartialOrderToTrivial();
			
			//newQueryVariables = potentials.getChanceAndDecisionVariables();
			//newQueryVariables.removeAll(variablesToEliminate);
			boolean isLastElimOfChanceOrDecision = isLastElimOfChanceOrDecisions(gsdagNode);
			TablePotential posteriorUtility = performVariableEliminationScheme(purpose, queryVariables, evidence,
				constantPotentials, conditioningVariables, variablesToEliminate, potentials, isLastElimOfChanceOrDecision);
			
			//if (posteriorUtility!=null){
				//potentials.addPotential(posteriorUtility);
			//}
			gsdagNode.setPosteriorUtility(posteriorUtility);
			gsdagNode.setEvaluated(true);
		}
		
		for(SkeletonNode parent:gsdagNode.getParents()){
			GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
			gsdagNodeParent.setPotentials((MarkovDecisionNetwork) gsdagNode.getPotentials().copy());
			performInferenceInGSDAGNode(gsdagNodeParent,purpose,queryVariables,evidence,constantPotentials);
		}
			
	}

	/**
	 * @param gsdagNode
	 * @return
	 */
	private boolean isLastElimOfChanceOrDecisions(GSDAGNode gsdagNode) {
		boolean isLast;
		Set<SkeletonNode> parents = gsdagNode.getParents();
		if (parents.size()==0){
			isLast = true;
		}
		else{
			GSDAGNode auxParent = (GSDAGNode) parents.iterator().next();
			isLast = auxParent.hasEmptyProbNodes()&&isLastElimOfChanceOrDecisions(auxParent);
		}
		return isLast;
	}

	private void combineResultPotentialsFromChildren(GSDAGNode gsdagNode) {
		Set<SkeletonNode> children = gsdagNode.children;
		int sizeChildren = children.size();
		Iterator<SkeletonNode> iterChildren = children.iterator();
		MarkovDecisionNetwork mdnResult = null;
		GSDAGNode firstChild = ((GSDAGNode)iterChildren.next());
		mdnResult = firstChild.getPotentials();
		//Obtain common utility relations
		if (sizeChildren>1)
		{
			Set<Potential> commonUtilityPotentials = obtainCommonUtilityRelations(gsdagNode);
			if (commonUtilityPotentials.size()<firstChild.getUtilityPotentials().size())
			{
				Set<TablePotential> differentUtilityPotentials = obtainDifferentUtilityPotentials(gsdagNode,commonUtilityPotentials);
				TablePotential maximum = DiscretePotentialOperations.maximize(differentUtilityPotentials);
				mdnResult.removePotentials(differentUtilityPotentials);
				mdnResult.addPotential(maximum);
			}
		}
		gsdagNode.setPotentials(mdnResult);
	}

	/**
	 * @param gsdagNode
	 * @param commonUtilityRelations
	 * @param firstChild 
	 * @return
	 */
	private Set<TablePotential> obtainDifferentUtilityPotentials(GSDAGNode gsdagNode,
			Set<Potential> commonUtilityPotentials)
			{
		
		Set<TablePotential> differentUtilityRelations = new HashSet<>();
		
		for (SkeletonNode child:gsdagNode.children)
		{
			List<Potential> auxElemDiffPot = new ArrayList<Potential>(); 
			List<Potential> childPotentials = ((GSDAGNode)child).getUtilityPotentials();
			auxElemDiffPot.addAll(childPotentials);
			auxElemDiffPot.removeAll(commonUtilityPotentials);
			List<TablePotential> auxElemDiffTablePot = new ArrayList<TablePotential>();
			for (Potential pot:auxElemDiffPot)
			{
				auxElemDiffTablePot.add((TablePotential) pot);
			}
			differentUtilityRelations.add(DiscretePotentialOperations.sum(auxElemDiffTablePot));
		}
		return differentUtilityRelations;
	}

	/**
	 * @param gsdagNode
	 * @return
	 */
	private Set<Potential> obtainCommonUtilityRelations(GSDAGNode gsdagNode) {
		Set<SkeletonNode> children = gsdagNode.children;
		Iterator<SkeletonNode> iterChildren = children.iterator();
		SkeletonNode child0 = iterChildren.next();
		SkeletonNode child1 = iterChildren.next();
		Set<Potential> intersection = new HashSet<>();
		intersection.addAll(((GSDAGNode) child0).getUtilityPotentials());
		intersection.removeAll(((GSDAGNode) child1).getUtilityPotentials());
		return intersection;		
	}


}
