/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableEliminationDAN;

import java.util.AbstractQueue;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Hashtable;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WriterException;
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
import org.openmarkov.io.probmodel.PGMXReader;
import org.openmarkov.io.probmodel.PGMXWriter;

/**
 * @author mluque
 *
 */
import org.openmarkov.core.model.network.State;

public class VariableEliminationDAN extends VariableElimination {
	
	
	private GSDAG gsdag;
	
	private static double MINUS_INFINITY = -100000;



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
		boolean readAndWrite = true;
		
		if (readAndWrite){
			PGMXWriter writer;
			writer = new PGMXWriter();
			try {
				writer.writeProbNet("/home/manolo/originalDAN.pgmx",probNet);
				writer.writeProbNet("/home/manolo/symmetrized.pgmx",this.probNet);
			} catch (WriterException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
			
			ProbNet readProbNet;
			PGMXReader reader = new PGMXReader();
			try {
				readProbNet = reader.loadProbNet("/home/manolo/symmetrized.pgmx").getProbNet();
			} catch (ParserException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}
		}
		
		try {
			gsdag = new GSDAG(this.probNet);
		} catch (NodeNotFoundException e) {
			e.printStackTrace();
		}
		
		SkeletonTest.saveToFile(gsdag.toStringForGraphviz(),"/home/manolo/gsdag.dot");
		
		
		
	}
	
	public static ProbNet symmetrizeNetwork(ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException,
	IncompatibleEvidenceException, ProbNodeNotFoundException {
		Variable newVariable;
		ProbNode newProbNode;
		TablePotential newPotential;
		 List<Variable> variablesToOrder;
		 List<Variable> origTopologicalOrder;
		 boolean hasAParentDummy;
		 boolean requiresDummy;
		 boolean isNotNullNewPotential;
		
	    ProbNet newNet = new ProbNet(origNet.getNetworkType());
        newNet.setName(origNet.getName());
        addConstraints(origNet, newNet);
        
        Map<Variable,State> dummyStates = new Hashtable<Variable,State>();
        // Adds variables and create corresponding nodes. Also add potentials
        variablesToOrder = getChanceDecisionAndOrdinaryUtilityVariables(origNet);        
        origTopologicalOrder = ProbNetOperations.sortTopologically(origNet,variablesToOrder);
        for (Variable origVariable:origTopologicalOrder)
        {
			ProbNode origProbNode = origNet.getProbNode(origVariable);
			TablePotential jointProbNodePotential = null;
			NodeType nodeType = origProbNode.getNodeType();
			hasAParentDummy = hasAParentDummyState(origProbNode,dummyStates,newNet);
			jointProbNodePotential = combineRestrictionsRevelationConditionsAndPotential(origProbNode,origNet);
			requiresDummy = requiresDummyState(origProbNode,dummyStates,jointProbNodePotential,newNet);
			newVariable = createNewVariableAndSetDummyState(origVariable,requiresDummy,dummyStates);
         	newNet.addProbNode(newVariable,nodeType);
         	newProbNode = newNet.getProbNode(newVariable);
         	addLinksFromParents(newProbNode,newNet,origProbNode,origNet);
			newPotential = obtainNewProbOrUtilityPotential(newVariable,nodeType,
					jointProbNodePotential, requiresDummy, hasAParentDummy,
					origProbNode, origVariable, newProbNode, origNet, newNet,
					dummyStates);
         	isNotNullNewPotential = newPotential != null;
   			if (nodeType == NodeType.CHANCE || nodeType == NodeType.DECISION)
			{
				if (newPotential!=null){
					normalizeOrFixProbAndTransformUtility(newPotential,newVariable,nodeType,requiresDummy);
				}
           		newProbNode.setAlwaysObserved(origProbNode.isAlwaysObserved());
           	}
   			if (nodeType == NodeType.CHANCE || nodeType == NodeType.UTILITY)
			{
				if (isNotNullNewPotential)
				{
					newProbNode.setPotential(newPotential);
					if (nodeType == NodeType.UTILITY)
		           	{
		        		newPotential.setUtilityVariable(newVariable);
		        	}
				}
			}
			else
			{
				if (isNotNullNewPotential && newPotential.getVariables().size()>1)
				{//There are restrictions that must be artificially added
					Variable newArtificialUtilityVariable;
					newArtificialUtilityVariable = new Variable(obtainNameArtificialUtilityVariable(origNet,origVariable));
	     			ProbNode artificialUtilityNode= newNet.addProbNode(newArtificialUtilityVariable, NodeType.UTILITY);
	     			//Add links to the artificial utility node
	     			for (Variable var:newPotential.getVariables())
	     			{
	     				newNet.addLink(newNet.getProbNode(var), artificialUtilityNode, true);
	     			}
	     			newPotential.setUtilityVariable(newArtificialUtilityVariable);
	     			artificialUtilityNode.setPotential(newPotential);
				}
			}  
        }
		return newNet;
	}

	/**
	 * @param origNet
	 * @param newNet
	 */
	private static void addConstraints(ProbNet origNet, ProbNet newNet) {
		// copy constraints
        int numConstraints = origNet.getConstraints().size();
        for (int i = 1; i < numConstraints; i++) {
            try {
                newNet.addConstraint(origNet.getConstraints().get(i), false);
            } catch (ConstraintViolationException e) { }
        }
	}


	/**
	 * @param newPotential
	 * @param newVariable 
	 * @param nodeType 
	 * @param requiresDummy 
	 */
	private static void normalizeOrFixProbAndTransformUtility(
			TablePotential newPotential, Variable newVariable, NodeType nodeType, boolean requiresDummy) {
		double[] values = newPotential.values;
		
		int numStates = newVariable.getNumStates();
		switch (nodeType){
		case CHANCE:
			normalizeOrFixProbIfNecessary(values, numStates);
			break;
		case DECISION:
			transformUtility(values, numStates,requiresDummy);
			break;
		default:
		}
		
	}

	private static void transformUtility(double[] values, int numStates,boolean requiresDummy) {
		//Fix according to the value of requiresDummy
		for (int i=0;i<values.length;i=i+numStates)
		{
			double sum = sum(values,i,numStates);
			if (areEqualDouble(sum,0.0))
			{
				if (requiresDummy){
					values[i+numStates-1]=1.0;
				}
				else{
					for (int j=i;j<i+numStates;j++)
					{
						values[j] = 1.0;
					}
				}
			}
		}
		
		for (int i=0;i<values.length;i++){
			//values[i] = (values[i]==1)?0.0:Double.NEGATIVE_INFINITY;
			values[i] = (values[i]==1)?0.0:MINUS_INFINITY;
		}
	}

	private static void normalizeOrFixProbIfNecessary(double[] values, int numStates) {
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
			add = add || (parents.size()==0)||(getProbNode(parents.get(0)).getNodeType()!=NodeType.UTILITY);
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
					Node newParentNode = newParentProbNode.getNode();
					if ((auxLink.getNode1()==newParentNode)&&(auxLink.getNode2()==newNode)){
						//Link newLink = newGraph.getLink(newParentProbNode.getNode(), newNode, true);
						auxLink.setRevealingStates(Arrays.asList(((ProbNode)newParentNode.getObject()).getVariable().getStates()));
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
	private static boolean requiresDummyState(ProbNode origProbNode,Map<Variable, State> dummyStates,
			TablePotential jointProbNodePotential, ProbNet newNet) throws ProbNodeNotFoundException {
		boolean requiresDummy = false;
		NodeType nodeType = origProbNode.getNodeType();
		boolean isChance = (nodeType==NodeType.CHANCE);
		boolean isDecision = (nodeType==NodeType.DECISION);
		
		requiresDummy = (hasAParentDummyState(origProbNode,dummyStates,newNet) || hasAZeroColumn(origProbNode, jointProbNodePotential))
				&& (isChance || (isDecision && !thereAreParentsWithoutRestrictionArcToTheNode(origProbNode)));
	
		return requiresDummy;
	}
	
	private static boolean thereAreParentsWithoutRestrictionArcToTheNode(ProbNode origProbNode) {
		boolean thereAre = false;
		ProbNet origNet = origProbNode.getProbNet();
		Iterator<Link> iter = origNet.getGraph().getLinks().iterator();
		while (iter.hasNext() && !thereAre){
			Link link = iter.next();
			thereAre = link.getNode2()==origProbNode.getNode()&&!link.hasRestrictions();
		}
		return thereAre;
	}


	private static boolean hasAZeroColumn(ProbNode origProbNode, TablePotential jointProbNodePotential) {
		int numStatesOrigVariable = origProbNode.getVariable().getNumStates();
		boolean hasZeroColumn = false;
		if (jointProbNodePotential!=null){
		double []values = jointProbNodePotential.getValues();
		for (int i=0;(i<values.length)&&!hasZeroColumn;i=i+numStatesOrigVariable)
		{
			hasZeroColumn = haveZeroMass(values,i,numStatesOrigVariable);
		}
		}
		return hasZeroColumn;
	}
	
	
	private static boolean hasAParentDummyState(ProbNode origProbNode, Map<Variable, State> dummyStates, ProbNet newNet) throws ProbNodeNotFoundException{
		boolean hasAParentDummyState = false;
		// It requires dummy if a parent has dummy
					List<Node> parents = origProbNode.getNode().getParents();
					for (int i=0;(i<parents.size())&&!hasAParentDummyState;i++)
					{
						Variable newParentVariable = getNewParentVariable(
								newNet, parents.get(i));
						hasAParentDummyState = dummyStates.containsKey(newParentVariable);
					}
					return hasAParentDummyState;
	}

	/**
	 * @param newNet
	 * @param node 
	 * @param parents
	 * @param i
	 * @return
	 * @throws ProbNodeNotFoundException
	 */
	private static Variable getNewParentVariable(ProbNet newNet, Node node) throws ProbNodeNotFoundException {
		ProbNode probNodeParent = getProbNode(node);
		Variable probNodeParentVariable = probNodeParent.getVariable();
		Variable newParentVariable = newNet.getVariable(probNodeParentVariable.getName());
		return newParentVariable;
	}
	
		
	
	private static boolean hasAParentWithoutDummyState(ProbNode origProbNode, Map<Variable, State> dummyStates, ProbNet newNet) throws ProbNodeNotFoundException{
		boolean hasAParentWithoutDummyState = false;
		// It requires dummy if all parents have dummy state
					List<Node> parents = origProbNode.getNode().getParents();
					for (int i=0;(i<parents.size())&&!hasAParentWithoutDummyState;i++)
					{
						Variable newParentVariable = getNewParentVariable(newNet, parents.get(i));
						hasAParentWithoutDummyState = !dummyStates.containsKey(newParentVariable);
					}
					return hasAParentWithoutDummyState;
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
	
	
	
	private boolean isMaximumGreaterThanOne(double [] x){
		boolean isGreater = false;
		
		for (int i=0;i<x.length&&!isGreater;i++){
			isGreater = x[i]>1.0;
		}
		return isGreater;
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
		
		List<Potential> origProbNodePotentials = origProbNode.getPotentials();
		
		NodeType origProbNodeType = origProbNode.getNodeType();
		if (origProbNodeType==NodeType.CHANCE||origProbNodeType==NodeType.UTILITY)
		{
			Potential firstPotOrigProbNodePotentials = origProbNodePotentials.get(0);
			TablePotential origProbOrUtilityPotential = (TablePotential) firstPotOrigProbNodePotentials.tableProject(null, null).get(0);
			allProbNodePotentials.add(origProbOrUtilityPotential);
		}
		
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
		if (origProbNodeType==NodeType.CHANCE||origProbNodeType==NodeType.DECISION)
		{
			if (product!=null){
				ArrayList<Variable> newOrderVariables = new ArrayList<Variable>();
				Variable origProbNodeVariable = origProbNode.getVariable();
				newOrderVariables.add(origProbNodeVariable);
				for (Variable var:product.getVariables())
				{
					if (var!=origProbNodeVariable){
						newOrderVariables.add(var);
					}
				}
					newPotential = DiscretePotentialOperations.reorder(product, newOrderVariables);
			}
			else{
				newPotential = null;
			}
		}
		else{//NodeType.UTILITY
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
	 * @param newVariable 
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
			Variable newVariable, NodeType nodeType, TablePotential jointProbNodePotential,
			boolean requiresDummy, boolean hasAParentDummy,
			ProbNode origProbNode, Variable origVariable, ProbNode newProbNode,
			ProbNet origNet, ProbNet newNet, Map<Variable, State> dummyStates)
			throws NonProjectablePotentialException, WrongCriterionException,
			ProbNodeNotFoundException {
		TablePotential newPotential;
		List<Potential> origProbNodePotentials = origProbNode.getPotentials();
		TablePotential origPotential;
		
		if( ((origProbNodePotentials != null)
				&& (origProbNodePotentials.size() > 0))||(jointProbNodePotential!=null)) {
			// Map<State,TablePotential> oldPotentials = new HashMap<>();
			//if (nodeType!=NodeType.DECISION){
			if (nodeType==NodeType.UTILITY){
				Potential firstPotential = origProbNode.getPotentials().get(0);
				origPotential = (TablePotential) (firstPotential
						.tableProject(null, null)).get(0);
			}
			else{
				origPotential = jointProbNodePotential;
			}
			List<Variable> newVariables = new ArrayList<>();
			double[] newValues;

			List<Variable> origVariables = origPotential.getVariables();

			for (Variable var : origVariables) {
				newVariables.add(newNet.getVariable(var.getName()));
			}

			PotentialRole newPotRole = (nodeType != NodeType.DECISION) ? origPotential
					.getPotentialRole() : PotentialRole.UTILITY;

			newPotential = new TablePotential(newVariables, newPotRole);
			double[] origValues = origPotential.values;
			boolean requiresDegenerateTable = requiresDummy || hasAParentDummy;
			if (requiresDegenerateTable) {
				int indexDummyState = newProbNode.getVariable().getNumStates() - 1;
				int numConfigurations = newPotential.getTableSize();

				newValues = new double[numConfigurations];
				int indexOrigVariable = 0;
				boolean isChance = nodeType == NodeType.CHANCE;
				boolean isDecision = nodeType == NodeType.DECISION;
				if (isChance || isDecision) {
					indexOrigVariable = origVariables.indexOf(origVariable);
				}
				for (int i = 0; i < numConfigurations; i++) {
					double auxNewValue;
					int[] conf = newPotential.getConfiguration(i);
					auxNewValue = calculateNewValue(newVariable,nodeType, dummyStates,
							origPotential, newVariables, origValues,
							indexDummyState, indexOrigVariable, conf,requiresDummy);
					newValues[i] = auxNewValue;
				}
			} else {
				newValues = origValues;
			}

			newPotential.setValues(newValues);
			newPotential.setPotentialRole(origPotential.getPotentialRole());
		} else {
			newPotential = null;
		}

		return newPotential;
	}

	/**
	 * @param newVariable 
	 * @param nodeType
	 * @param dummyStates
	 * @param origPotential
	 * @param newVariables
	 * @param origValues
	 * @param indexDummyState
	 * @param indexOrigVariable
	 * @param conf
	 * @param requiresDummy 
	 * @return
	 */
	private static double calculateNewValue(Variable newVariable, NodeType nodeType,
			Map<Variable, State> dummyStates, TablePotential origPotential,
			List<Variable> newVariables, double[] origValues,
			int indexDummyState, int indexOrigVariable, int[] conf, boolean requiresDummy) {
		double auxNewValue;
		boolean isConfDummy;
		boolean isChance = nodeType == NodeType.CHANCE;
		boolean isDecision = nodeType == NodeType.DECISION;
		isConfDummy = (isChance||isDecision)&&conf[indexOrigVariable]==indexDummyState;
		if (correspondsToDummyState(newVariable,newVariables,dummyStates,conf,nodeType))
		{
			if (isChance || isDecision)
			{
				if (isDecision&&!requiresDummy){
					auxNewValue = 1.0;
				}
				else{
					auxNewValue = isConfDummy?1.0:0.0;
				}
			}
			/*else if (isDecision)
			{
				auxNewValue = (isConfDummy?0.0:Double.NEGATIVE_INFINITY);
			}*/
			else
			{
				auxNewValue = 0.0;
			}
		}
		else
		{
			if (isChance || isDecision)
			{
				auxNewValue =  (isConfDummy&&(isChance||(isDecision&&requiresDummy)))?0.0:origValues[origPotential.getPosition(conf)];
			}
			/*else if (isDecision)
			{
				if (isConfDummy || areEqualDouble(origValues[origPotential.getPosition(conf)],0.0))
				{
					auxNewValue = Double.NEGATIVE_INFINITY;
				}
				else
				{
					auxNewValue = 0.0;
				}
			}*/
			else{
				auxNewValue = origValues[origPotential.getPosition(conf)];
			}
		}
		return auxNewValue;
	}
	
	
	private static boolean correspondsToDummyState(Variable newVariable, List<Variable> newVariables, Map<Variable, State> dummyStates, int[] conf, NodeType nodeType){
		/*return ((nodeType==NodeType.CHANCE || nodeType==NodeType.UTILITY) && isAParentTakingDummyValue(newVariable,newVariables,dummyStates,conf))||
				(nodeType==NodeType.DECISION && everyParentIsTakingDummyValue(newVariable,newVariables,dummyStates,conf));*/
		return (isAParentTakingDummyValue(newVariable,newVariables,dummyStates,conf));
	}

	/**
	 * @param newVariable 
	 * @param newVariables
	 * @param dummyStates
	 * @param conf
	 * @return
	 */
	private static boolean isAParentTakingDummyValue(
			Variable newVariable, List<Variable> newVariables, Map<Variable, State> dummyStates,
			int[] conf) {
		
		boolean isTakingDummy = false;
		
		for (int i=0;(i<newVariables.size())&&!isTakingDummy;i++)
		{
			Variable var = newVariables .get(i);
			isTakingDummy =  parentTakesDummyValue(newVariable, newVariables, dummyStates, conf,
					var);
		}
		return isTakingDummy;
	}

	/**
	 * @param newVariable
	 * @param newVariables
	 * @param dummyStates
	 * @param conf
	 * @param var
	 * @return
	 */
	private static boolean parentTakesDummyValue(Variable newVariable,
			List<Variable> newVariables, Map<Variable, State> dummyStates,
			int[] conf, Variable var) {
		return var!=newVariable && dummyStates.containsKey(var)&&
				var.getStates()[conf[newVariables.indexOf(var)]]==dummyStates.get(var);
	}
				
		/**
		 * @param newVariable 
		 * @param newVariables
		 * @param dummyStates
		 * @param conf
		 * @return
		 */
		private static boolean everyParentIsTakingDummyValue(
				Variable newVariable, List<Variable> newVariables, Map<Variable, State> dummyStates,
				int[] conf) {
			
			boolean everyTakingDummy = true;
			
			for (int i=0;(i<newVariables.size())&&everyTakingDummy;i++){
				Variable var = newVariables .get(i);
				everyTakingDummy = parentTakesDummyValue(newVariable, newVariables, dummyStates,
						conf, var);
			}
			return everyTakingDummy;
		}				

	/**
	 * @param requiresDenerateTable 
	 * @param origVariable 
	 * @param dummyStates 
	 * @return
	 */
	private static Variable createNewVariableAndSetDummyState(Variable origVariable, boolean requiresDummy, Map<Variable, State> dummyStates) {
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
			State dummyState = new State(nameDummyState);
			newStates[lengthNewStates-1] = dummyState;
			dummyStates.put(newVariable, dummyState);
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
	
	private static String obtainNameArtificialUtilityVariable(ProbNet probNet,Variable decision) {
		String prefixCandidateName = "dummyUtilityRestrictions"+ decision.getName();
		boolean isValidName = false;
		String candidateName = prefixCandidateName;
		int i = 0;
		while (!isValidName)
		{
			try {
				isValidName = (probNet.getVariable(candidateName)==null);
			} catch (ProbNodeNotFoundException e) {
				isValidName = true;
			}
			if (!isValidName)
			{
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

		prunedProbNet = network;

		try {
			projectedTablePotentials = prunedProbNet.tableProjectPotentials(evidence);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			throw new IncompatibleEvidenceException("Unexpected inference exception :"
					+ e1.getMessage());
		}

		markovNetworkInference = createMarkovDecisionNetwork(prunedProbNet,projectedTablePotentials,purpose);
		
		GSDAGNode sink = (GSDAGNode) gsdag.sink;
		
		sink.setPotentials(markovNetworkInference);
		
		Queue<GSDAGNode> toProcess;
	    toProcess = new LinkedList<>();
	    toProcess.add(sink);
	    
	    while (!toProcess.isEmpty()){
	    	performInferenceInGSDAGNode(toProcess.poll(), purpose,queryVariables,evidence,toProcess);
	    }
		
		//performInferenceInGSDAGNode(sink, purpose,queryVariables,evidence);
			
		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose, ((GSDAGNode) gsdag.root).getPotentials(),((GSDAGNode) gsdag.root).getPosteriorUtility(),queryVariables);
		
		return posteriorProbOrUtil;
		
	}
	
	
	/**
	 * This method has been designed to be used in both states: PRERESOLUTION
	 * and POSTRESOLUTION. It implements the basic variable elimination scheme.
	 * In PRESOLUTION state it computes the optimized policies and the global
	 * utility. In POSTRESOLUTION state it calculates the posterior
	 * probabilities and utilities.
	 * @param toProcess 
	 * 
	 * @param network
	 * @throws WrongGraphStructureException 
	 * @throws WrongCriterionException
	 */
	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode,InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence, Queue<GSDAGNode> toProcess)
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
			Set<SkeletonNode> children = gsdagNode.children;
			if (!children.isEmpty())
			{
				GSDAGNode uniqueChild = (GSDAGNode)children.iterator().next();
				gsdagNode.setPotentials((MarkovDecisionNetwork) uniqueChild.getPotentials().copy());
			}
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
				conditioningVariables, variablesToEliminate, potentials, isLastElimOfChanceOrDecision);
			
			//if (posteriorUtility!=null){
				//potentials.addPotential(posteriorUtility);
			//}
			gsdagNode.setPosteriorUtility(posteriorUtility);
			gsdagNode.setEvaluated(true);
		}
		if (gsdagNode.isEvaluated()){
			for(SkeletonNode parent:gsdagNode.getParents()){
				GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
				//gsdagNodeParent.setPotentials((MarkovDecisionNetwork) gsdagNode.getPotentials().copy());
				toProcess.add(gsdagNodeParent);
				//performInferenceInGSDAGNode(gsdagNodeParent,purpose,queryVariables,evidence);
			}
		}
			
	}
	
	
	private boolean hasAUtilityPotentialWithNullVariable(MarkovDecisionNetwork mdn){
		List<Potential> potentials = mdn.getPotentialsByRole(PotentialRole.UTILITY);
		boolean has = false;
			for (int i=0;i<potentials.size()&&!has;i++){
				TablePotential auxPot = (TablePotential) potentials.get(i);
				has = auxPot.getUtilityVariable()==null;
			}
		return has;
		
	}
	
	
	private boolean hasCorruptedProbPotentials(MarkovDecisionNetwork mdn){
		List<Potential> potentials = mdn.getPotentials();
		boolean corrupt = false;
			for (int i=0;i<potentials.size()&&!corrupt;i++){
				TablePotential auxPot = (TablePotential) potentials.get(i);
				corrupt = auxPot.getPotentialRole()==PotentialRole.CONDITIONAL_PROBABILITY&&isMaximumGreaterThanOne(auxPot.values);
			}
		return corrupt;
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
		mdnResult = firstChild.getPotentials().copy();
		mdnResult.removePotentials(PotentialRole.UTILITY);
		//Obtain common utility relations
		if (sizeChildren>1)
		{
			Set<Potential> commonUtilityPotentials = obtainCommonUtilityRelations(gsdagNode);
			for (Potential pot:commonUtilityPotentials){
				mdnResult.addPotential(pot);
			}
			if (commonUtilityPotentials.size()<firstChild.getUtilityPotentials().size())
			{
				Set<TablePotential> differentUtilityPotentials = extractDifferentUtilityPotentials(gsdagNode,commonUtilityPotentials);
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
	private Set<TablePotential> extractDifferentUtilityPotentials(GSDAGNode gsdagNode,
			Set<Potential> commonUtilityPotentials)
			{
		
		Set<TablePotential> differentUtilityRelations = new HashSet<>();
		
		for (SkeletonNode child:gsdagNode.children)
		{
			List<Potential> auxElemDiffPot = new ArrayList<Potential>(); 
			Set<Potential> childPotentials = ((GSDAGNode)child).getUtilityPotentials();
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
		GSDAGNode child0 = (GSDAGNode) iterChildren.next();
		//GSDAGNode child1 = (GSDAGNode) iterChildren.next();
		Set<Potential> intersection = new HashSet<>();
		//Set<Potential> child1UtilPotentials = ((GSDAGNode) child1).getUtilityPotentials();
		for (Potential pot:((GSDAGNode) child0).getUtilityPotentials())
		{  
			boolean appears = true;
			Iterator<SkeletonNode> iter = children.iterator();
			while(appears && iter.hasNext()){
				appears =  ((GSDAGNode) iter.next()).getUtilityPotentials().contains(pot);
			}
			if (appears)
			{
				intersection.add(pot);
			}
		}			
		return intersection;		
	}


}
