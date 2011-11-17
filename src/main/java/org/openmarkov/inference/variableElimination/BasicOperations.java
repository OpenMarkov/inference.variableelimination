package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;

public class BasicOperations {
	private static ProbNet network;
	
	public static ProbNet obtainCopyByReducingSuperValueNodes(ProbNet probNet,boolean keepComponentsSuperValueNodes){
		network = probNet.copy();
		removeSuperValueNodes();
		return network;
	}

	
	private static void removeSuperValueNodes() {
		ArrayList<Variable> utilityVariables = network.getVariables(
				NodeType.UTILITY);
		ArrayList <Node> nodes = new ArrayList<Node>(0);
		// add links between supervalue nodes and the next chance nodes 
		for (Variable utilityVariable:utilityVariables){
			if ( isSuperValueNode( utilityVariable) ){
				getChanceAncestors(utilityVariable, nodes);
				for (Node ancestor:nodes){
					try {
						network.addLink( 
								((ProbNode)ancestor.getObject()).getVariable(), 
								utilityVariable, true);
					} catch (NodeNotFoundException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
				nodes.clear();
			}
		}
		//remove links between supervalue nodes and  their utility parents
		for (Variable utilityVariable:utilityVariables){
			if (isSuperValueNode(utilityVariable)) {
				Node utilityNode = network.getProbNode(utilityVariable).getNode();
				//ArrayList<Node> parent =  utilityNode.getParents();
 				for (Node parent:utilityNode.getParents()){
					ProbNode probNode = ((ProbNode) parent.getObject() );
					if (probNode.getNodeType() == NodeType.UTILITY ){
						network.removeLink(probNode.getVariable(), utilityVariable, true);
						
					}
				}
			}
		}
		
	}

	/**
	 * This method gets the chance ancestors
	 * @param utilityVariable
	 * @param parents the parents of the utilityVariable
	 */
	private static void getChanceAncestors(Variable utilityVariable, ArrayList<Node> parents) {
		ProbNode utilityProbNode = network.getProbNode( utilityVariable );
		Node utilityNode = utilityProbNode.getNode();
		
		for ( Node parent:utilityNode.getParents() ){
			ProbNode parentProbNode = ((ProbNode)parent.getObject() );
			if ( (parentProbNode.getNodeType() == NodeType.UTILITY) && 
					( isSuperValueNode ( parentProbNode.getVariable() ) )){
				getChanceAncestors(parentProbNode.getVariable(), parents);
			}else if ( parentProbNode.getNodeType() == NodeType.UTILITY) {
				parents.addAll(parent.getParents());
			}else{
				parents.add(parent);
			} 
		}
		
	}
	

	/**
	 * Gets if the variable parameter is a supervalue node  
	 * @param utilityVariable the variable to test
	 * @return true if the variable is a supervalue node. False if does not
	 */
	private static boolean isSuperValueNode(Variable utilityVariable) {
		ProbNode utilityProbNode = network.getProbNode( utilityVariable );
		Node utilityNode = utilityProbNode.getNode();
		int numOfUtilityParents = 0;
		for (Node parent:utilityNode.getParents()){
			if (( (ProbNode)parent.getObject() ).getNodeType() == NodeType.UTILITY ){
				//if the node has two or more utility parents then is a super value node
				if ((numOfUtilityParents ++) >= 2 ) ;
				  return true;
			}
		}
		return false;
	}


}
