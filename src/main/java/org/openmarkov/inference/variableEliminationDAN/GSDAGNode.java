//package org.openmarkov.inference.variableEliminationDAN;
//
//import java.util.ArrayList;
//import java.util.HashSet;
//import java.util.Iterator;
//import java.util.List;
//import java.util.Set;
//
//import org.openmarkov.core.exception.IncompatibleEvidenceException;
//import org.openmarkov.core.exception.NormalizeNullVectorException;
//import org.openmarkov.core.exception.UnexpectedInferenceException;
//import org.openmarkov.core.exception.WrongCriterionException;
//import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
//import org.openmarkov.core.model.network.EvidenceCase;
//import org.openmarkov.core.model.network.MarkovDecisionNetwork;
//import org.openmarkov.core.model.network.ProbNet;
//import org.openmarkov.core.model.network.Node;
//import org.openmarkov.core.model.network.Variable;
//import org.openmarkov.core.model.network.potential.Potential;
//import org.openmarkov.core.model.network.potential.PotentialRole;
//import org.openmarkov.core.model.network.potential.TablePotential;
//import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
//import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
//import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;
//
//public class GSDAGNode extends SkeletonNode {
//	
//	boolean isEvaluated;
//	
//	TablePotential posteriorUtility;
//	
//	
//	public TablePotential getPosteriorUtility() {
//		return posteriorUtility;
//	}
//
//	public void setPosteriorUtility(TablePotential posteriorUtility) {
//		this.posteriorUtility = posteriorUtility;
//	}
//
//	public boolean isEvaluated() {
//		return isEvaluated;
//	}
//
//	public void setEvaluated(boolean isEvaluated) {
//		this.isEvaluated = isEvaluated;
//	}
//
//	public enum GSDAGNodeType {
//			CHANCE,DECISION,BRANCH;
//	}
//
//	GSDAGNodeType type;
//
//	public GSDAGNodeType getType() {
//		return type;
//	}
//
//	public void setType(GSDAGNodeType type) {
//		this.type = type;
//	}
//
//	public GSDAGNode(Set<Node> decsWithoutObsDescendant, Set<Node> futureMinusNodes) {
//		super(decsWithoutObsDescendant, futureMinusNodes);
//		isEvaluated = false;
//	}
//	
//	/**
//	 * @return
//	 */
//	public String toStringShapeForGraphviz() {
//		String string = null;
//		switch (type){
//		case DECISION:
//			string = "decision";
//			break;
//		case CHANCE:
//			string = "ellipse";
//			break;
//		case BRANCH:
//			string = "decision";
//			break;
//		}
//		return string;
//	}
//	
//	MarkovDecisionNetwork potentials;
//
//	public MarkovDecisionNetwork getPotentials() {
//		return potentials;
//	}
//
//	public void setPotentials(MarkovDecisionNetwork potentials) {
//		this.potentials = potentials;
//	}
//
//	/**
//	 * @return
//	 */
//	public boolean areAllChildrenEvaluated() {
//		boolean allEvaluated = true;
//		Iterator<SkeletonNode> iter = children.iterator();
//		while (allEvaluated&&iter.hasNext()){
//			allEvaluated = ((GSDAGNode) iter.next()).isEvaluated();
//		}
//		return allEvaluated;
//	}
//	
//	
//	
//	public Set<Potential> getUtilityPotentials(){
//		Set<Potential> util = new HashSet<>();
//		util.addAll(potentials.getPotentialsByRole(PotentialRole.UTILITY));
//		for (Potential pot:potentials.getConstantPotentials()){
//			if (pot.getPotentialRole()==PotentialRole.UTILITY)
//			{
//				util.add(pot);
//			}
//			
//		}
//		return util;
//	}
//
//	public void expungeMarkovNetworkOfChildrenIfPossible() {
//		if (children != null){
//			for (SkeletonNode auxNode: children){
//				((GSDAGNode) auxNode).expungeMarkovNetworkIfPossible();
//				
//			}
//		}
//		
//	}
//	
//	public void expungeMarkovNetworkIfPossible() {
//		boolean expunge = true;
//		if ((parents != null) && (parents.size()>0)){
//		Iterator<SkeletonNode> iter = parents.iterator();
//		for (int i = 0; (i<parents.size()) && expunge; i++){
//			GSDAGNode auxNode = (GSDAGNode) iter.next();
//			expunge = auxNode.isEvaluated;
//		}
//		if (expunge){
//			potentials = null;
//		}
//		}
//		
//		
//	}
//
//	public List<Potential> getListOfPotentials() {
//		List<Potential> list = null;
//		if (potentials != null){
//			list = potentials.getPotentials();
//		}		
//		return list;
//	}
//	
//	
//
//}
