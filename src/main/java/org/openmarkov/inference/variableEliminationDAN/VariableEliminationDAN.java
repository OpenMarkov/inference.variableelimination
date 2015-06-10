/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

// TODO Adapt this class to changes in inference.
//package org.openmarkov.inference.variableEliminationDAN;
//
//import java.util.ArrayList;
//import java.util.Arrays;
//import java.util.HashSet;
//import java.util.Hashtable;
//import java.util.Iterator;
//import java.util.LinkedList;
//import java.util.List;
//import java.util.Map;
//import java.util.Queue;
//import java.util.Set;
//
//import org.openmarkov.core.exception.ConstraintViolationException;
//import org.openmarkov.core.exception.IncompatibleEvidenceException;
//import org.openmarkov.core.exception.InvalidStateException;
//import org.openmarkov.core.exception.NodeNotFoundException;
//import org.openmarkov.core.exception.NonProjectablePotentialException;
//import org.openmarkov.core.exception.NotEvaluableNetworkException;
//import org.openmarkov.core.exception.UnexpectedInferenceException;
//import org.openmarkov.core.exception.WrongCriterionException;
//import org.openmarkov.core.exception.WrongGraphStructureException;
//import org.openmarkov.core.inference.AlgorithmPerformanceMonitoring;
//import org.openmarkov.core.inference.BasicOperations;
//import org.openmarkov.core.inference.PartialOrder;
//import org.openmarkov.core.inference.annotation.InferenceAnnotation;
//import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
//import org.openmarkov.core.model.graph.Link;
//import org.openmarkov.core.model.network.EvidenceCase;
//import org.openmarkov.core.model.network.MarkovDecisionNetwork;
//import org.openmarkov.core.model.network.Node;
//import org.openmarkov.core.model.network.NodeType;
//import org.openmarkov.core.model.network.ProbNet;
//import org.openmarkov.core.model.network.ProbNetOperations;
//import org.openmarkov.core.model.network.State;
//import org.openmarkov.core.model.network.Variable;
//import org.openmarkov.core.model.network.VariableType;
//import org.openmarkov.core.model.network.modelUncertainty.Tools;
//import org.openmarkov.core.model.network.potential.Intervention;
//import org.openmarkov.core.model.network.potential.Potential;
//import org.openmarkov.core.model.network.potential.PotentialRole;
//import org.openmarkov.core.model.network.potential.TablePotential;
//import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
//import org.openmarkov.core.model.network.potential.sdag.SDAGIntervention;
//import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
//import org.openmarkov.inference.variableElimination.VariableElimination;
//import org.openmarkov.inference.variableElimination.VariableEliminationEssential;
//import org.openmarkov.inference.variableEliminationDAN.GSDAGNode.GSDAGNodeType;
//
//@InferenceAnnotation(name = "VariableEliminationDAN")
//public class VariableEliminationDAN extends VariableElimination implements AlgorithmPerformanceMonitoring {
//
//
//	ArrayList<Double> storageSpaceRequired;
//
//	boolean computeStorageSpaceRequired;
//
//
//	private GSDAG gsdag;
//
//	public GSDAG getGsdag() {
//		return gsdag;
//	}
//
//	private static double MINUS_INFINITY = -100000000;
//
//	public static void checkEvaluability(ProbNet probNet) throws NotEvaluableNetworkException {
//		if(!(probNet.getNetworkType() instanceof DecisionAnalysisNetworkType))
//		{
//			VariableElimination.checkEvaluability(probNet);
//		}
//	}
//
//	/**
//	 * @param probNet
//	 * @throws NotEvaluableNetworkException
//	 * @throws NodeNotFoundException
//	 * @throws NodeNotFoundException
//	 * @throws IncompatibleEvidenceException
//	 * @throws WrongCriterionException
//	 * @throws NonProjectablePotentialException
//	 */
//	public VariableEliminationDAN(ProbNet probNet) throws NotEvaluableNetworkException,
//			NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException,
//			NodeNotFoundException {
//		this(probNet, false);
//	}
//
//	/**
//	 * @param probNet
//	 * @throws NotEvaluableNetworkException
//	 * @throws NodeNotFoundException
//	 * @throws NodeNotFoundException
//	 * @throws IncompatibleEvidenceException
//	 * @throws WrongCriterionException
//	 * @throws NonProjectablePotentialException
//	 */
//	public VariableEliminationDAN(ProbNet probNet,boolean computeStorageSpaceRequired)
//			throws NotEvaluableNetworkException, NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException, NodeNotFoundException {
//
//		super(symmetrizeNetwork(BasicOperations.removeSuperValueNodes(probNet, null, false, true,null)));
//
//		try {
//			gsdag = new GSDAG(this.probNet);
//		} catch (NodeNotFoundException e) {
//			e.printStackTrace();
//		}
//
//		useCoalescedInterventions = true;
//		this.computeStorageSpaceRequired = computeStorageSpaceRequired;
//		if (computeStorageSpaceRequired){
//			storageSpaceRequired = new ArrayList<>();
//		}
//	}
//
//	public static ProbNet symmetrizeNetwork(ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException,
//			IncompatibleEvidenceException, NodeNotFoundException {
//		Variable newVariable;
//		Node newNode;
//		TablePotential newPotential;
//		List<Variable> variablesToOrder;
//		List<Variable> origTopologicalOrder;
//		boolean hasAParentDummy;
//		boolean requiresDummy;
//		boolean isNotNullNewPotential;
//
//		ProbNet newNet = new ProbNet(origNet.getNetworkType());
//		newNet.setName(origNet.getName());
//		addConstraints(origNet, newNet);
//
//		Map<String,State> dummyStates = new Hashtable<String,State>();
//		// Adds variables and create corresponding nodes. Also add potentials
//		variablesToOrder = getChanceDecisionAndOrdinaryUtilityVariables(origNet);
//		origTopologicalOrder = ProbNetOperations.sortTopologically(origNet,variablesToOrder);
//		for (Variable origVariable:origTopologicalOrder)
//		{
//			Node origNode = origNet.getNode(origVariable);
//			TablePotential jointNodePotential = null;
//			NodeType nodeType = origNode.getNodeType();
//			jointNodePotential = combineRestrictionsRevelationConditionsAndPotential(origNode,origNet);
//			requiresDummy = requiresDummyState(origNode,dummyStates,jointNodePotential,newNet);
//			newVariable = createNewVariableAndSetDummyState(origVariable,requiresDummy,dummyStates);
//			newNet.addNode(newVariable,nodeType);
//			newNode = newNet.getNode(newVariable);
//			addLinksFromParents(newNode,newNet,origNode,origNet);
//			hasAParentDummy = hasAParentDummyState(origNode,dummyStates,newNet);
//			newPotential = obtainNewProbOrUtilityPotential(newVariable,nodeType,
//					jointNodePotential, requiresDummy, hasAParentDummy,
//					origNode, origVariable, newNode, origNet, newNet,
//					dummyStates);
//			isNotNullNewPotential = newPotential != null;
//			if (nodeType == NodeType.CHANCE || nodeType == NodeType.DECISION)
//			{
//				if (newPotential!=null){
//					normalizeOrFixProbAndTransformUtility(newPotential,newVariable,nodeType,requiresDummy);
//				}
//				newNode.setAlwaysObserved(origNode.isAlwaysObserved());
//			}
//			if (nodeType == NodeType.CHANCE || nodeType == NodeType.UTILITY)
//			{
//				if (isNotNullNewPotential)
//				{
//					newNode.setPotential(newPotential);
//					if (nodeType == NodeType.UTILITY)
//					{
//						newPotential.setUtilityVariable(newVariable);
//					}
//				}
//			}
//			else
//			{
//				if (isNotNullNewPotential && newPotential.getVariables().size()>1)
//				{//There are restrictions that must be artificially added
//					Variable newArtificialUtilityVariable;
//					newArtificialUtilityVariable = new Variable(obtainNameArtificialUtilityVariable(origNet,origVariable));
//					Node artificialUtilityNode= newNet.addNode(newArtificialUtilityVariable, NodeType.UTILITY);
//					//Add links to the artificial utility node
//					for (Variable var:newPotential.getVariables())
//					{
//						newNet.addLink(newNet.getNode(var), artificialUtilityNode, true);
//					}
//					newPotential.setUtilityVariable(newArtificialUtilityVariable);
//					artificialUtilityNode.setPotential(newPotential);
//				}
//			}
//		}
//		return newNet;
//	}
//
//	/**
//	 * @param origNet
//	 * @param newNet
//	 */
//	private static void addConstraints(ProbNet origNet, ProbNet newNet) {
//		// copy constraints
//		int numConstraints = origNet.getConstraints().size();
//		for (int i = 1; i < numConstraints; i++) {
//			try {
//				newNet.addConstraint(origNet.getConstraints().get(i), false);
//			} catch (ConstraintViolationException e) { }
//		}
//	}
//
//
//	/**
//	 * @param newPotential
//	 * @param newVariable
//	 * @param nodeType
//	 * @param requiresDummy
//	 */
//	private static void normalizeOrFixProbAndTransformUtility(
//			TablePotential newPotential, Variable newVariable, NodeType nodeType, boolean requiresDummy) {
//		double[] values = newPotential.values;
//
//		int numStates = newVariable.getNumStates();
//		switch (nodeType){
//			case CHANCE:
//				normalizeOrFixProbIfNecessary(values, numStates);
//				break;
//			case DECISION:
//				transformUtility(values, numStates,requiresDummy);
//				break;
//			default:
//		}
//
//	}
//
//	private static void transformUtility(double[] values, int numStates,boolean requiresDummy) {
//		//Fix according to the value of requiresDummy
//		for (int i=0;i<values.length;i=i+numStates)
//		{
//			double sum = sum(values,i,numStates);
//			if (areEqualDouble(sum,0.0))
//			{
//				if (requiresDummy){
//					values[i+numStates-1]=1.0;
//				}
//				else{
//					for (int j=i;j<i+numStates;j++)
//					{
//						values[j] = 1.0;
//					}
//				}
//			}
//		}
//
//		for (int i=0;i<values.length;i++){
//			//values[i] = (values[i]==1)?0.0:Double.NEGATIVE_INFINITY;
//			values[i] = (values[i]==1)?0.0:MINUS_INFINITY;
//		}
//	}
//
//	private static void normalizeOrFixProbIfNecessary(double[] values, int numStates) {
//		for (int i=0;i<values.length;i=i+numStates)
//		{
//			double sum = sum(values,i,numStates);
//			if (areEqualDouble(sum,0.0))
//			{
//				values[i+numStates-1]=1.0;
//			}
//			else if (!areEqualDouble(sum,1.0))
//			{
//				for (int j=i;j<i+numStates;j++)
//				{
//					values[j] = values[j] / sum;
//				}
//			}
//		}
//	}
//
//
//
//
//
//	private static boolean areEqualDouble(double x,double y){
//		return  Math.abs(x-y)<DiscretePotentialOperations.maxRoundErrorAllowed;
//	}
//
//	/**
//	 * @param origNet
//	 * @return
//	 */
//	private static List<Variable> getChanceDecisionAndOrdinaryUtilityVariables(
//			ProbNet origNet) {
//		List<Variable> variables;
//
//		variables = new ArrayList<>();
//		for (Variable var:origNet.getVariables()){
//			Node varNode = origNet.getNode(var);
//			NodeType nodeType = varNode.getNodeType();
//			boolean add = (nodeType==NodeType.CHANCE||(nodeType==NodeType.DECISION));
//			List<Node> parents = varNode.getParents();
//			add = add || parents.size()==0 || parents.get(0).getNodeType()!=NodeType.UTILITY;
//			if (add){
//				variables.add(var);
//			}
//		}
//		return variables;
//	}
//
//	/**
//	 * @param newNode
//	 * @param newNet
//	 * @param origNode
//	 * @param origNet
//	 * @throws NodeNotFoundException
//	 */
//	private static void addLinksFromParents(Node newNode,
//											ProbNet newNet, Node origNode, ProbNet origNet) throws NodeNotFoundException {
//
//		List<Node> origParents = origNode.getParents();
//
//		for (Node origParent:origParents){
//			Node newParentNode = newNet.getNode(getVariable(origParent).getName());
//			newNet.addLink(newParentNode,newNode,true);
//			Link<Node> origLink = origNet.getLink(origParent,origNode, true);
//			if (origLink.hasRevealingConditions()){
//				boolean linkFound = false;
//				List<Link<Node>> newNetLinks = newNet.getLinks();
//				for (int i=0;i<newNetLinks.size()&&!linkFound;i++){
//					Link<Node> auxLink = newNetLinks.get(i);
//					if ((auxLink.getNode1()==newParentNode)&&(auxLink.getNode2()==newNode)){
//						//Link newLink = newGraph.getLink(newParentNode.getNode(), newNode, true);
//						auxLink.setRevealingStates(Arrays.asList(newParentNode.getVariable().getStates()));
//						linkFound = true;
//					}
//				}
//			}
//		}
//	}
//
//
//	private static Variable getVariable(Node node){
//		return node.getVariable();
//	}
//
//	/**
//	 * @param origNode
//	 * @param dummyStates
//	 * @param jointNodePotential
//	 * @param newNet
//	 * @return
//	 * @throws NodeNotFoundException
//	 */
//	private static boolean requiresDummyState(Node origNode,Map<String, State> dummyStates,
//											  TablePotential jointNodePotential, ProbNet newNet) throws NodeNotFoundException {
//		boolean requiresDummy = false;
//		NodeType nodeType = origNode.getNodeType();
//		boolean isChance = (nodeType==NodeType.CHANCE);
//		boolean isDecision = (nodeType==NodeType.DECISION);
//
//		requiresDummy = (hasAParentDummyState(origNode,dummyStates,newNet) || hasAZeroColumn(origNode, jointNodePotential))
//				&& (isChance || (isDecision && !thereAreParentsWithoutRestrictionArcToTheNode(origNode)));
//
//		return requiresDummy;
//	}
//
//	private static boolean thereAreParentsWithoutRestrictionArcToTheNode(Node origNode) {
//		boolean thereAre = false;
//		ProbNet origNet = origNode.getProbNet();
//		Iterator<Link<Node>> iter = origNet.getLinks().iterator();
//		while (iter.hasNext() && !thereAre){
//			Link<Node> link = iter.next();
//			thereAre = link.getNode2()==origNode&&!link.hasRestrictions();
//		}
//		return thereAre;
//	}
//
//
//	private static boolean hasAZeroColumn(Node origNode, TablePotential jointNodePotential) {
//		int numStatesOrigVariable = origNode.getVariable().getNumStates();
//		boolean hasZeroColumn = false;
//		if (jointNodePotential!=null){
//			double []values = jointNodePotential.getValues();
//			for (int i=0;(i<values.length)&&!hasZeroColumn;i=i+numStatesOrigVariable)
//			{
//				hasZeroColumn = haveZeroMass(values,i,numStatesOrigVariable);
//			}
//		}
//		return hasZeroColumn;
//	}
//
//
//	private static boolean hasAParentDummyState(Node origNode, Map<String, State> dummyStates, ProbNet newNet) throws NodeNotFoundException{
//		boolean hasAParentDummyState = false;
//		// It requires dummy if a parent has dummy
//		List<Node> parents = origNode.getParents();
//		for (int i=0;(i<parents.size())&&!hasAParentDummyState;i++)
//		{
//			Variable newParentVariable = getNewParentVariable(
//					newNet, parents.get(i));
//			hasAParentDummyState = dummyStates.containsKey(newParentVariable.getName());
//		}
//		return hasAParentDummyState;
//	}
//
//	/**
//	 * @param newNet
//	 * @param parentNode
//	 * @return
//	 * @throws NodeNotFoundException
//	 */
//	private static Variable getNewParentVariable(ProbNet newNet, Node parentNode) throws NodeNotFoundException {
//		Variable parentVariable = parentNode.getVariable();
//		Variable newParentVariable = newNet.getVariable(parentVariable.getName());
//		return newParentVariable;
//	}
//	
//	/*private static boolean hasAParentWithoutDummyState(Node origNode,
//			Map<Variable, State> dummyStates, ProbNet newNet) throws NodeNotFoundException {
//		boolean hasAParentWithoutDummyState = false;
//		// It requires dummy if all parents have dummy state
//		List<Node> parents = origNode.getParents();
//		for (int i = 0; (i < parents.size()) && !hasAParentWithoutDummyState; i++) {
//			Variable newParentVariable = getNewParentVariable(newNet, parents.get(i));
//			hasAParentWithoutDummyState = !dummyStates.containsKey(newParentVariable);
//		}
//		return hasAParentWithoutDummyState;
//	}*/
//
//	/**
//	 * @param values
//	 * @param basePosition
//	 * @param numValuesToCheck
//	 * @return
//	 */
//	private static boolean haveZeroMass(double[] values, int basePosition,
//										int numValuesToCheck) {
//		return isSumEqualToX(0.0,values,basePosition,numValuesToCheck);
//	}
//
//
//	private static double sum(double[] values, int basePosition,
//							  int numValuesToCheck){
//		double sum = 0.0;
//
//		int limit = basePosition + numValuesToCheck;
//		for (int i=basePosition;i<limit;i++)
//		{
//			sum = sum + values[i];
//		}
//		return sum;
//	}
//	
//	
//	
//	/*private boolean isMaximumGreaterThanOne(double [] x){
//		boolean isGreater = false;
//		
//		for (int i=0;i<x.length&&!isGreater;i++){
//			isGreater = x[i]>1.0;
//		}
//		return isGreater;
//	}*/
//
//	/**
//	 * @param x
//	 * @param values
//	 * @param basePosition
//	 * @param numValuesToCheck
//	 * @return
//	 */
//	private static boolean isSumEqualToX(double x,double[] values, int basePosition,
//										 int numValuesToCheck) {
//		double sum = 0.0;
//
//		int limit = basePosition + numValuesToCheck;
//		for (int i=basePosition;i<limit;i++)
//		{
//			sum = sum + values[i];
//		}
//		return Math.abs(sum-x)<DiscretePotentialOperations.maxRoundErrorAllowed;
//	}
//
//
//	private static TablePotential combineRestrictionsRevelationConditionsAndPotential(Node origNode,
//
//																					  ProbNet origNet) throws NonProjectablePotentialException, WrongCriterionException {
//
//		List<TablePotential> allNodePotentials = new ArrayList<>();
//
//		List<Potential> origNodePotentials = origNode.getPotentials();
//
//		NodeType origNodeType = origNode.getNodeType();
//		if (origNodeType==NodeType.CHANCE||origNodeType==NodeType.UTILITY)
//		{
//			Potential firstPotOrigNodePotentials = origNodePotentials.get(0);
//			TablePotential origProbOrUtilityPotential = (TablePotential) firstPotOrigNodePotentials.tableProject(null, null).get(0);
//			allNodePotentials.add(origProbOrUtilityPotential);
//		}
//
//		for (Link<Node> link:origNet.getLinks()){
//			Node linkNode2 = link.getNode2();
//			if (linkNode2==origNode){
//				if (link.hasRestrictions()){
//					allNodePotentials.add((TablePotential) ((link.getRestrictionsPotential()).tableProject(null, null)).get(0));
//				}
//				if (link.hasRevealingConditions()){
//					allNodePotentials.add(constructPotentialFromRevelationArc(origNode,link.getNode1(),link.getRevealingStates()));
//				}
//			}
//		}
//		TablePotential product = DiscretePotentialOperations.multiply(allNodePotentials);
//
//		TablePotential newPotential;
//		if (origNodeType==NodeType.CHANCE||origNodeType==NodeType.DECISION)
//		{
//			if (product!=null){
//				ArrayList<Variable> newOrderVariables = new ArrayList<Variable>();
//				Variable origNodeVariable = origNode.getVariable();
//				newOrderVariables.add(origNodeVariable);
//				for (Variable var:product.getVariables())
//				{
//					if (var!=origNodeVariable){
//						newOrderVariables.add(var);
//					}
//				}
//				newPotential = DiscretePotentialOperations.reorder(product, newOrderVariables);
//			}
//			else{
//				newPotential = null;
//			}
//		}
//		else{//NodeType.UTILITY
//			newPotential = product;
//		}
//		return newPotential;
//
//
//
//	}
//
//	private static TablePotential constructPotentialFromRevelationArc(Node childNode, Node parentNode,
//																	  List<State> revealingStates) {
//		List<Variable> variables;
//		variables = new ArrayList<>();
//		variables.add(childNode.getVariable());
//		Variable parentVariable = parentNode.getVariable();
//		variables.add(parentVariable);
//		TablePotential newPotential = new TablePotential(variables,PotentialRole.CONDITIONAL_PROBABILITY);
//		double []newValues;
//		int numConfigurations = newPotential.getTableSize();
//
//		newValues = new double[numConfigurations];
//
//		for (int i=0;i<numConfigurations;i++){
//			int [] conf = newPotential.getConfiguration(i);
//			State[] parentVariableStates = parentVariable.getStates();
//			newValues[i] = (revealingStates.contains(parentVariableStates[conf[1]]))?1:0;
//		}
//		newPotential.setValues(newValues);
//
//		return newPotential;
//	}
//
//
//	/**
//	 * @param newVariable
//	 * @param nodeType
//	 * @param jointNodePotential
//	 * @param requiresDummy
//	 * @param hasAParentDummy
//	 * @param origNode
//	 * @param origVariable
//	 * @param origNet
//	 * @param newNet
//	 * @param dummyStates
//	 * @throws WrongCriterionException
//	 * @throws NonProjectablePotentialException
//	 * @throws NodeNotFoundException
//	 */
//	private static TablePotential obtainNewProbOrUtilityPotential(
//			Variable newVariable, NodeType nodeType, TablePotential jointNodePotential,
//			boolean requiresDummy, boolean hasAParentDummy,
//			Node origNode, Variable origVariable, Node newNode,
//			ProbNet origNet, ProbNet newNet, Map<String, State> dummyStates)
//			throws NonProjectablePotentialException, WrongCriterionException,
//			NodeNotFoundException {
//		TablePotential newPotential;
//		List<Potential> origNodePotentials = origNode.getPotentials();
//		TablePotential origPotential;
//
//		if( ((origNodePotentials != null)
//				&& (origNodePotentials.size() > 0))||(jointNodePotential!=null)) {
//			// Map<State,TablePotential> oldPotentials = new HashMap<>();
//			//if (nodeType!=NodeType.DECISION){
//			if (nodeType==NodeType.UTILITY){
//				Potential firstPotential = origNode.getPotentials().get(0);
//				origPotential = (TablePotential) (firstPotential
//						.tableProject(null, null)).get(0);
//			}
//			else{
//				origPotential = jointNodePotential;
//			}
//			List<Variable> newVariables = new ArrayList<>();
//			double[] newValues;
//
//			List<Variable> origVariables = origPotential.getVariables();
//
//			for (Variable var : origVariables) {
//				newVariables.add(newNet.getVariable(var.getName()));
//			}
//
//			PotentialRole newPotRole = (nodeType != NodeType.DECISION) ? origPotential
//					.getPotentialRole() : PotentialRole.UTILITY;
//
//			newPotential = new TablePotential(newVariables, newPotRole);
//			double[] origValues = origPotential.values;
//			boolean requiresDegenerateTable = requiresDummy || hasAParentDummy;
//			if (requiresDegenerateTable) {
//				int indexDummyState = newNode.getVariable().getNumStates() - 1;
//				int numConfigurations = newPotential.getTableSize();
//
//				newValues = new double[numConfigurations];
//				int indexOrigVariable = 0;
//				boolean isChance = nodeType == NodeType.CHANCE;
//				boolean isDecision = nodeType == NodeType.DECISION;
//				if (isChance || isDecision) {
//					indexOrigVariable = origVariables.indexOf(origVariable);
//				}
//				for (int i = 0; i < numConfigurations; i++) {
//					double auxNewValue;
//					int[] conf = newPotential.getConfiguration(i);
//					auxNewValue = calculateNewValue(newVariable,nodeType, dummyStates,
//							origPotential, newVariables, origValues,
//							indexDummyState, indexOrigVariable, conf,requiresDummy);
//					newValues[i] = auxNewValue;
//				}
//			} else {
//				newValues = origValues;
//			}
//
//			newPotential.setValues(newValues);
//			newPotential.setPotentialRole(origPotential.getPotentialRole());
//		} else {
//			newPotential = null;
//		}
//
//		return newPotential;
//	}
//
//	/**
//	 * @param newVariable
//	 * @param nodeType
//	 * @param dummyStates
//	 * @param origPotential
//	 * @param newVariables
//	 * @param origValues
//	 * @param indexDummyState
//	 * @param indexOrigVariable
//	 * @param conf
//	 * @param requiresDummy
//	 * @return
//	 */
//	private static double calculateNewValue(Variable newVariable, NodeType nodeType,
//											Map<String, State> dummyStates, TablePotential origPotential,
//											List<Variable> newVariables, double[] origValues,
//											int indexDummyState, int indexOrigVariable, int[] conf, boolean requiresDummy) {
//		double auxNewValue;
//		boolean isConfDummy;
//		boolean isChance = nodeType == NodeType.CHANCE;
//		boolean isDecision = nodeType == NodeType.DECISION;
//		isConfDummy = (isChance||isDecision)&&conf[indexOrigVariable]==indexDummyState;
//		if (correspondsToDummyState(newVariable,newVariables,dummyStates,conf,nodeType))
//		{
//			if (isChance || isDecision)
//			{
//				if (isDecision&&!requiresDummy){
//					auxNewValue = 1.0;
//				}
//				else{
//					auxNewValue = isConfDummy?1.0:0.0;
//				}
//			}
//			/*else if (isDecision)
//			{
//				auxNewValue = (isConfDummy?0.0:Double.NEGATIVE_INFINITY);
//			}*/
//			else
//			{
//				auxNewValue = 0.0;
//			}
//		}
//		else
//		{
//			if (isChance || isDecision)
//			{
//				auxNewValue =  (isConfDummy&&(isChance||(isDecision&&requiresDummy)))?0.0:origValues[origPotential.getPosition(conf)];
//			}
//			/*else if (isDecision)
//			{
//				if (isConfDummy || areEqualDouble(origValues[origPotential.getPosition(conf)],0.0))
//				{
//					auxNewValue = Double.NEGATIVE_INFINITY;
//				}
//				else
//				{
//					auxNewValue = 0.0;
//				}
//			}*/
//			else{
//				auxNewValue = origValues[origPotential.getPosition(conf)];
//			}
//		}
//		return auxNewValue;
//	}
//
//
//	private static boolean correspondsToDummyState(Variable newVariable, List<Variable> newVariables, Map<String, State> dummyStates, int[] conf, NodeType nodeType){
//		/*return ((nodeType==NodeType.CHANCE || nodeType==NodeType.UTILITY) && isAParentTakingDummyValue(newVariable,newVariables,dummyStates,conf))||
//				(nodeType==NodeType.DECISION && everyParentIsTakingDummyValue(newVariable,newVariables,dummyStates,conf));*/
//		return (isAParentTakingDummyValue(newVariable,newVariables,dummyStates,conf));
//	}
//
//	/**
//	 * @param newVariable
//	 * @param newVariables
//	 * @param dummyStates
//	 * @param conf
//	 * @return
//	 */
//	private static boolean isAParentTakingDummyValue(
//			Variable newVariable, List<Variable> newVariables, Map<String, State> dummyStates,
//			int[] conf) {
//
//		boolean isTakingDummy = false;
//
//		for (int i=0;(i<newVariables.size())&&!isTakingDummy;i++)
//		{
//			Variable var = newVariables .get(i);
//			isTakingDummy =  parentTakesDummyValue(newVariable, newVariables, dummyStates, conf,
//					var);
//		}
//		return isTakingDummy;
//	}
//
//	/**
//	 * @param newVariable
//	 * @param newVariables
//	 * @param dummyStates
//	 * @param conf
//	 * @param var
//	 * @return
//	 */
//	private static boolean parentTakesDummyValue(Variable newVariable,
//												 List<Variable> newVariables, Map<String, State> dummyStates,
//												 int[] conf, Variable var) {
//		return var!=newVariable && dummyStates.containsKey(var.getName())&&
//				var.getStates()[conf[newVariables.indexOf(var)]]==dummyStates.get(var.getName());
//	}
//				
//	/*	*//**
//	 * @param newVariable
//	 * @param newVariables
//	 * @param dummyStates
//	 * @param conf
//	 * @return
//	 *//*
//		private static boolean everyParentIsTakingDummyValue(
//				Variable newVariable, List<Variable> newVariables, Map<String, State> dummyStates,
//				int[] conf) {
//			
//			boolean everyTakingDummy = true;
//			
//			for (int i=0;(i<newVariables.size())&&everyTakingDummy;i++){
//				Variable var = newVariables .get(i);
//				everyTakingDummy = parentTakesDummyValue(newVariable, newVariables, dummyStates,
//						conf, var);
//			}
//			return everyTakingDummy;
//		}				
//*/
//	/**
//	 * @param origVariable
//	 * @param requiresDummy
//	 * @param dummyStates
//	 * @return
//	 */
//	private static Variable createNewVariableAndSetDummyState(Variable origVariable, boolean requiresDummy, Map<String, State> dummyStates) {
//		State [] newStates;
//		State [] origStates;
//		Variable newVariable;
//		origStates = origVariable.getStates();
//		if (!requiresDummy)
//		{
//			newVariable = new Variable(origVariable);
//		}
//		else
//		{
//			int origStatesLength = origStates.length;
//			int lengthNewStates = origStatesLength+1;
//			newStates = new State[lengthNewStates];
//			copyStatesFromTo(origStates,newStates);
//			newVariable = new Variable(origVariable);
//			String nameDummyState = null;
//			nameDummyState = obtainNameDummyState(newVariable, origStatesLength);
//			State dummyState = new State(nameDummyState);
//			newStates[lengthNewStates-1] = dummyState;
//			dummyStates.put(newVariable.getName(), dummyState);
//			newVariable.setStates(newStates);
//		}
//		return newVariable;
//	}
//
//	/**
//	 * @param origStates
//	 * @param newStates
//	 */
//	private static void copyStatesFromTo(State[] origStates, State[] newStates) {
//		for (int i=0;i<origStates.length;i++){
//			newStates[i] = origStates[i];
//		}
//	}
//
//
//	private static String obtainNameDummyState(Variable variable, int numStatesB) {
//		String prefixCandidateName = "dummyState"+ variable.getName();
//		boolean isValidName = false;
//		String candidateName = prefixCandidateName;
//		int i = 0;
//		while (!isValidName){
//			try {
//				variable.getStateIndex(candidateName);
//			} catch (InvalidStateException e) {
//				isValidName = true;
//			}
//			//isValidName = !((indexCandidateName>=0)&&(indexCandidateName<numStatesB));
//			if (!isValidName){
//				candidateName = prefixCandidateName + i;
//				i = i + 1;
//			}
//		}
//		return candidateName;
//	}
//
//	private static String obtainNameArtificialUtilityVariable(ProbNet probNet,Variable decision) {
//		String prefixCandidateName = "dummyUtilityRestrictions"+ decision.getName();
//		boolean isValidName = false;
//		String candidateName = prefixCandidateName;
//		int i = 0;
//		while (!isValidName)
//		{
//			try {
//				isValidName = (probNet.getVariable(candidateName)==null);
//			} catch (NodeNotFoundException e) {
//				isValidName = true;
//			}
//			if (!isValidName)
//			{
//				candidateName = prefixCandidateName + i;
//				i = i + 1;
//			}
//		}
//		return candidateName;
//	}
//
//
//
//
//
//	/*
//	 * @param statesTotalRestriction
//	 * @param oldPotential
//	 * @param variableA
//	 * @param variableB
//	 * @param newStatesB
//	 * @param indexDummyState2
//	 * @return A new values degenerated from the original potential. The output is prepared to be set as field values in a
//	 * TablePotential with the variables in the same order than the original one.
//	 * We assume the dummy state will be the last one in variableB.
//	 */
///*	private static double[] degenerateProbOrUtilityPotential(Set<State> statesTotalRestriction,
//			TablePotential oldPotential, Variable variableA, Variable variableB, State[] newStatesB) {
//
//		List<Variable> newVariables = new ArrayList<>();
//
//		Variable newVariableB = new Variable(variableB.getName(), newStatesB);
//
//		List<Variable> oldVariables = oldPotential.getVariables();
//
//		for (Variable var : oldVariables) {
//			newVariables.add((var != variableB) ? var : newVariableB);
//		}
//
//		Set<Integer> indexesStatesTotalRestriction = new HashSet<>();
//
//		for (State state : statesTotalRestriction) {
//			indexesStatesTotalRestriction.add(variableA.getStateIndex(state));
//		}
//
//		TablePotential newPotential = new TablePotential(newVariables, oldPotential.getPotentialRole());
//		int indexDummyState = newStatesB.length - 1;
//
//		int numConfigurations = newPotential.getTableSize();
//		double[] oldValues = oldPotential.values;
//		double[] newValues = new double[numConfigurations];
//		int indexVariableA = oldVariables.indexOf(variableA);
//		int indexVariableB = oldVariables.indexOf(variableB);
//		for (int i = 0; i < numConfigurations; i++) {
//			double auxNewValue;
//			int[] conf = newPotential.getConfiguration(i);
//			boolean valueBIsDummy = conf[indexVariableB] == indexDummyState;
//			if (indexesStatesTotalRestriction.contains(conf[indexVariableA])) {
//				auxNewValue = valueBIsDummy ? 1.0 : 0.0;
//			} else {
//				auxNewValue = valueBIsDummy ? 0.0 : oldValues[oldPotential.getPosition(conf)];
//			}
//			newValues[i] = auxNewValue;
//		}
//
//		return newValues;
//	}*/
//
//	@Override
//	protected ProbNet constructCooperPolicyNetwork(ProbNet network, InferencePurpose purpose,
//												   List<Variable> informationalPredecessors, List<Variable> utilityVariables) {
//		return network;
//	}
//
//	@Override
//	protected TablePotential performInference(ProbNet network, InferencePurpose purpose,
//											  List<Variable> queryVariables, EvidenceCase evidence) throws UnexpectedInferenceException,
//			IncompatibleEvidenceException {
//		MarkovDecisionNetwork markovNetworkInference = null;
//		ProbNet prunedProbNet = null;
//		List<TablePotential> projectedTablePotentials;
//		TablePotential posteriorProbOrUtil = null;
//
//		prunedProbNet = network;
//
//		try {
//			projectedTablePotentials = prunedProbNet.tableProjectPotentials(evidence);
//		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
//			throw new IncompatibleEvidenceException("Unexpected inference exception :"
//					+ e1.getMessage());
//		}
//
//		markovNetworkInference = createMarkovDecisionNetwork(prunedProbNet,projectedTablePotentials,purpose);
//
//		GSDAGNode sink = (GSDAGNode) gsdag.sink;
//
//		sink.setPotentials(markovNetworkInference);
//
//		Queue<GSDAGNode> toProcess;
//		toProcess = new LinkedList<>();
//		toProcess.add(sink);
//
//		while (!toProcess.isEmpty()){
//			performInferenceInGSDAGNode(toProcess.poll(), purpose,queryVariables,evidence,toProcess);
//		}
//
//		//performInferenceInGSDAGNode(sink, purpose,queryVariables,evidence);
//
//		GSDAGNode gsdagNodeRoot = (GSDAGNode) gsdag.root;
//		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose, gsdagNodeRoot.getPotentials(),gsdagNodeRoot.getPosteriorUtility(),
//				queryVariables,getDecisionsUntilEnd(gsdagNodeRoot), conditioningVariables);
//
//		return posteriorProbOrUtil;
//
//	}
//
//
//	/**
//	 * This method has been designed to be used in both states: PRERESOLUTION
//	 * and POSTRESOLUTION. It implements the basic variable elimination scheme.
//	 * In PRESOLUTION state it computes the optimized policies and the global
//	 * utility. In POSTRESOLUTION state it calculates the posterior
//	 * probabilities and utilities.
//	 * @param gsdagNode
//	 * @param purpose
//	 * @param queryVariables
//	 * @param evidence
//	 * @param toProcess
//	 *
//	 * @throws WrongGraphStructureException
//	 * @throws WrongCriterionException
//	 */
//	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode, InferencePurpose purpose,
//											 List<Variable> queryVariables, EvidenceCase evidence, Queue<GSDAGNode> toProcess)
//			throws UnexpectedInferenceException, IncompatibleEvidenceException {
//
//		if (!gsdagNode.isEvaluated) {
//			switch (gsdagNode.type) {
//				case BRANCH:
//
//					if (gsdagNode.areAllChildrenEvaluated()) {
//						combineResultPotentialsFromChildren(gsdagNode);
//						gsdagNode.setEvaluated(true);
//					}
//
//					break;
//				case CHANCE:
//				case DECISION:
//					Set<SkeletonNode> children = gsdagNode.children;
//					if (!children.isEmpty()) {
//						GSDAGNode uniqueChild = (GSDAGNode) children.iterator().next();
//						MarkovDecisionNetwork pots;
//						MarkovDecisionNetwork uniqueChildPotentials = (MarkovDecisionNetwork) uniqueChild.getPotentials();
//						pots = (uniqueChild.getParents().size() == 1)? uniqueChildPotentials: uniqueChildPotentials.copy();
//						gsdagNode.setPotentials(pots);
//					}
//					List<Variable> variablesToEliminate = new ArrayList<Variable>();
//					// Build list of variables to eliminate
//					for (Node node : gsdagNode.getNodes()) {
//						variablesToEliminate.add(node.getVariable());
//					}
//
//					variablesToEliminate.removeAll(queryVariables);
//
//					MarkovDecisionNetwork potentials = gsdagNode.getPotentials();
//					potentials.resetPartialOrderToTrivial();
//
//					boolean isLastElimOfChanceOrDecision = isLastElimOfChanceOrDecisions(gsdagNode);
//					List<Variable> decisionsUntilEnd = getDecisionsUntilEnd(gsdagNode);
//
//
//					EliminationHeuristic heuristic;
//
//					// Create heuristic instance
//					heuristic = super.heuristicFactory(potentials, queryVariables,
//							evidence.getVariables(), conditioningVariables, variablesToEliminate);
//
//					VariableEliminationEssential variableEliminationScheme = null;
//
//					try {
//						variableEliminationScheme = new VariableEliminationEssential(potentials,heuristic,evidence,
//								variablesToEliminate);
//					} catch (NotEvaluableNetworkException e) {
//						e.printStackTrace();
//					}
//
//
//					TablePotential posteriorUtility = null;
//
//					if (variableEliminationScheme != null) {
//						posteriorUtility = variableEliminationScheme.performVariableEliminationScheme(queryVariables,
//								evidence,
//								conditioningVariables,
//								potentials,
//								isLastElimOfChanceOrDecision, decisionsUntilEnd);
//					}
//
//					gsdagNode.setPosteriorUtility(posteriorUtility);
//					gsdagNode.setEvaluated(true);
//			}
//		}
//		if (gsdagNode.isEvaluated()) {
//			gsdagNode.expungeMarkovNetworkOfChildrenIfPossible();
//			for (SkeletonNode parent : gsdagNode.getParents()) {
//				GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
//				toProcess.add(gsdagNodeParent);
//			}
//		}
//
//	}
//
//	@Override
//	protected void recordStatistics() {
//		if (computeStorageSpaceRequired){
//			storageSpaceRequired.add(calculateStorageSpace());
//		}
//	}
//
//	private Double calculateStorageSpace() {
//		Double space = 0.0;
//
//		for (Potential potential : getPotentialsGSDAG()){
//			try {
//
//				List<TablePotential> tableProject = potential.tableProject(null,null);
//				for (TablePotential auxTable:tableProject){
//					space = space + auxTable.values.length;
//				}
//			} catch (NonProjectablePotentialException | WrongCriterionException e) {
//				e.printStackTrace();
//			}
//		}
//		return space;
//	}
//
//	private Set<Potential> getPotentialsGSDAG(){
//		Set<SkeletonNode> nodes = this.gsdag.getNodesFromRoot();
//		Set<Potential> potentials = new HashSet<>();
//
//		for (SkeletonNode auxNode : nodes){
//			List<Potential> listOfPotentials = ((GSDAGNode) auxNode).getListOfPotentials();
//			if (listOfPotentials != null){
//				potentials.addAll(listOfPotentials);
//			}
//		}
//		return potentials;
//	}
//
//	private List<Variable> getDecisionsUntilEnd(GSDAGNode gsdagNode) {
//		List<Variable> decsUntilEnd = new ArrayList<>();
//
//		GSDAGNode nodeToProcess = gsdagNode;
//		while (nodeToProcess != this.gsdag.sink){
//			if (nodeToProcess.type == GSDAGNodeType.DECISION){
//				for (Node auxNode:nodeToProcess.nodes){
//					decsUntilEnd.add(auxNode.getVariable());
//				}
//			}
//			nodeToProcess = (GSDAGNode) nodeToProcess.children.iterator().next();
//		}
//		return decsUntilEnd;
//	}
//
//	/**
//	 * @param gsdagNode
//	 * @return
//	 */
//	private boolean isLastElimOfChanceOrDecisions(GSDAGNode gsdagNode) {
//		boolean isLast;
//		Set<SkeletonNode> parents = gsdagNode.getParents();
//		if (parents.size()==0){
//			isLast = true;
//		}
//		else{
//			GSDAGNode auxParent = (GSDAGNode) parents.iterator().next();
//			isLast = auxParent.hasEmptyNodes()&&isLastElimOfChanceOrDecisions(auxParent);
//		}
//		return isLast;
//	}
//
//	private void combineResultPotentialsFromChildren(GSDAGNode gsdagNode) {
//		Set<SkeletonNode> children = gsdagNode.children;
//		int sizeChildren = children.size();
//		Iterator<SkeletonNode> iterChildren = children.iterator();
//		MarkovDecisionNetwork mdnResult = null;
//		GSDAGNode firstChild = ((GSDAGNode)iterChildren.next());
//		mdnResult = firstChild.getPotentials().copy();
//		mdnResult.removePotentials(PotentialRole.UTILITY);
//		//Obtain common utility relations
//		if (sizeChildren>1)
//		{
//			Set<Potential> commonUtilityPotentials = obtainCommonUtilityRelations(gsdagNode);
//			for (Potential pot:commonUtilityPotentials){
//				mdnResult.addPotential(pot);
//			}
//			if (commonUtilityPotentials.size()<firstChild.getUtilityPotentials().size())
//			{
//				Hashtable<GSDAGNode, TablePotential> differentUtilityPotentials = extractDifferentUtilityPotentials(gsdagNode,commonUtilityPotentials);
//				List<TablePotential> listDifferentUtilityPotentials = new ArrayList<>();
//				State statesDummyVariable []= new State[differentUtilityPotentials.size()];
//				int i = 0;
//				for (GSDAGNode auxgsdagNode:differentUtilityPotentials.keySet()){
//					listDifferentUtilityPotentials.add(differentUtilityPotentials.get(auxgsdagNode));
//					statesDummyVariable[i]= new State(auxgsdagNode.getStrNodes());
//					i = i + 1;
//				}
//				Variable dummyVariable = new Variable("OD");
//				dummyVariable.setVariableType(VariableType.FINITE_STATES);
//				dummyVariable.setStates(statesDummyVariable);
//				TablePotential maximum = maximize(dummyVariable,listDifferentUtilityPotentials);
//				mdnResult.removePotentials(differentUtilityPotentials.values());
//				mdnResult.addPotential(maximum);
//			}
//		}
//		gsdagNode.setPotentials(mdnResult);
//	}
//
//
//
//
//
//
//
//
//	/**
//	 * @param listDifferentUtilityPotentials
//	 * @return The maximization of a list of potentials defined over the same
//	 *         variables. 'dummyVariable' is used to save the optimal
//	 *         Interventions in the maximization
//	 */
//	public static TablePotential maximize(Variable dummyVariable, List<TablePotential> listDifferentUtilityPotentials) {
//		TablePotential result;
//		List<TablePotential> reorderedPots;
//
//		if (listDifferentUtilityPotentials == null) {
//			result = null;
//		} else {
//			int numPotentials = listDifferentUtilityPotentials.size();
//			if (numPotentials == 0) {
//				result = null;
//			} else {
//				TablePotential potFirst = listDifferentUtilityPotentials.get(0);
//				List<Variable> variablesFirst = potFirst.getVariables();
//				reorderedPots = new ArrayList<>();
//				reorderedPots.add(potFirst);
//				for (int i = 1; i < listDifferentUtilityPotentials.size(); i++) {
//					reorderedPots.add(DiscretePotentialOperations.reorder(listDifferentUtilityPotentials.get(i), variablesFirst));
//				}
//				int lengthValues = potFirst.values.length;
//				double newValues[] = new double[lengthValues];
//				Intervention newInterventions[] = new Intervention[lengthValues];
//				int numStatesDummyVariable = dummyVariable.getNumStates();
//				for (int i = 0; i < lengthValues; i++) {
//					double[] utilities = new double[numStatesDummyVariable];
//					Intervention[] interventions = new Intervention[numStatesDummyVariable];
//					for (int indexPot = 0; indexPot < reorderedPots.size(); indexPot++) {
//						TablePotential auxPot = reorderedPots.get(indexPot);
//						utilities[indexPot] = auxPot.values[i];
//						Intervention[] auxInterventions = auxPot.interventions;
//						interventions[indexPot] = (auxInterventions!=null)?auxInterventions[i]:null;
//					}
//					newValues[i] = Tools.max(utilities);
//					Intervention auxIntervention = SDAGIntervention.optimalInterventionTakingOneOptimal(dummyVariable, utilities,
//							interventions,true);
//					if (auxIntervention.hasCycle()){
//						System.out.println("Intervention has a cycle");
//					}
//					newInterventions[i] = auxIntervention;
//				}
//
//				result = new TablePotential(variablesFirst, potFirst.getPotentialRole(), newValues);
//				result.interventions = newInterventions;
//				if (result.getPotentialRole() == PotentialRole.UTILITY) {
//					result.setUtilityVariable(potFirst.getUtilityVariable());
//				}
//			}
//		}
//		return result;
//	}
//
//	/**
//	 * @param gsdagNode
//	 * @param commonUtilityPotentials
//	 * @return
//	 */
//	private Hashtable<GSDAGNode,TablePotential> extractDifferentUtilityPotentials(GSDAGNode gsdagNode,
//																				  Set<Potential> commonUtilityPotentials)
//	{
//
//		Hashtable<GSDAGNode,TablePotential> differentUtilityRelations = new Hashtable<>();
//
//		for (SkeletonNode child:gsdagNode.children)
//		{
//			GSDAGNode gsdagNodeChild = (GSDAGNode)child;
//			List<Potential> auxElemDiffPot = new ArrayList<Potential>();
//			Set<Potential> childPotentials = gsdagNodeChild.getUtilityPotentials();
//			auxElemDiffPot.addAll(childPotentials);
//			auxElemDiffPot.removeAll(commonUtilityPotentials);
//			List<TablePotential> auxElemDiffTablePot = new ArrayList<TablePotential>();
//			for (Potential pot:auxElemDiffPot)
//			{
//				auxElemDiffTablePot.add((TablePotential) pot);
//			}
//			// Order potentials according the partial order in the scenario of the SDAG
//			List<Variable> decisionsUntilEnd = getDecisionsUntilEnd((GSDAGNode) child);
//			auxElemDiffTablePot = orderPotentialsByPartialOrder(auxElemDiffTablePot,decisionsUntilEnd);
//
//			TablePotential sumPot = DiscretePotentialOperations.sum(auxElemDiffTablePot);
//			differentUtilityRelations.put(gsdagNodeChild,sumPot);
//		}
//		return differentUtilityRelations;
//	}
//
//	/**
//	 * @param gsdagNode
//	 * @return
//	 */
//	private Set<Potential> obtainCommonUtilityRelations(GSDAGNode gsdagNode) {
//		Set<SkeletonNode> children = gsdagNode.children;
//		Iterator<SkeletonNode> iterChildren = children.iterator();
//		GSDAGNode child0 = (GSDAGNode) iterChildren.next();
//		//GSDAGNode child1 = (GSDAGNode) iterChildren.next();
//		Set<Potential> intersection = new HashSet<>();
//		//Set<Potential> child1UtilPotentials = ((GSDAGNode) child1).getUtilityPotentials();
//		for (Potential pot:((GSDAGNode) child0).getUtilityPotentials())
//		{
//			boolean appears = true;
//			Iterator<SkeletonNode> iter = children.iterator();
//			while(appears && iter.hasNext()){
//				appears =  ((GSDAGNode) iter.next()).getUtilityPotentials().contains(pot);
//			}
//			if (appears)
//			{
//				intersection.add(pot);
//			}
//		}
//		return intersection;
//	}
//
//	public boolean isEvaluable(ProbNet probNet) {
//		boolean evaluable = true;
//		try {
//			checkEvaluability(probNet);
//		} catch (NotEvaluableNetworkException e) {
//			evaluable = false;
//		}
//		return evaluable;
//	}
//
//
//	@Override
//	public List<Double> getStorageSpaceRequired() {
//		return storageSpaceRequired;
//	}
//
//	//@Override
//	protected List<Variable> getOrderedFutureDecisions(PartialOrder partialOrder, Variable variableToDelete,
//													   List<Variable> decisionsUntilEnd) {
//		return decisionsUntilEnd;
//	}
//	
//
//
//	
//}