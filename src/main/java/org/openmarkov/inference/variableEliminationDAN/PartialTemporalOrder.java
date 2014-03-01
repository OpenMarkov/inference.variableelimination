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
import java.util.List;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.graph.Graph;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;

/**
 * @author mluque
 * This class represents the Hasse diagram of the partial temporal order induced by the DAN.
 */
public class PartialTemporalOrder {
	ProbNet order;
	
	public ProbNet getOrder() {
		return order;
	}


	public PartialTemporalOrder(ProbNet probNet) throws ProbNodeNotFoundException{
		
		order = probNet.copy();
		
		//Only keep decision nodes
		for (ProbNode auxNode:order.getProbNodes()){
			//order.getGraph().removeLinks(auxNode.getNode());
			NodeType auxType = auxNode.getNodeType();
			//if ((auxType!=NodeType.CHANCE)&&(auxType!=NodeType.DECISION)){
			if (auxType!=NodeType.DECISION){
				order.removeProbNode(auxNode);
			}
		}
		
		Graph orderGraph = order.getGraph();
		List<Link> links = orderGraph.getLinks();
		
		//Add links from the revealed variable to the decisions that are children of the revealing decision
	/*	for (Link link:links){
			if (link.hasRevealingConditions()){
				Node dec = link.getNode1();
				List<Node> childrenOfDec = dec.getChildren();
				ProbNode probNodeObserved = order.getProbNode(link.getNode2());
				for (Node auxChild:childrenOfDec) {
					ProbNode probNodeAuxChild = order.getProbNode(auxChild);
					if (probNodeAuxChild.getNodeType()==NodeType.DECISION){
						order.addLink(probNodeObserved, probNodeAuxChild,true);
					}
				}
			}
		}*/
		
		//Add links from always observed variables to the decisions without parents
		/*List<ProbNode> parentlessDecisions = DecisionTreeBuilder.getParentlessDecisions(probNet);
		List<ProbNode> alwaysObservedVariables = DecisionTreeBuilder.getAlwaysObservedVariables(probNet);
		for (ProbNode observed:alwaysObservedVariables){
			for (ProbNode decision:parentlessDecisions){
				order.addLink(observed,decision,true);
			}
		}*/
			
		//Reduce the partial order relation to its covering relation
		/*links = orderGraph.getLinks();
		ArrayList<Link> linksToRemove = new ArrayList();
		for (ProbNode dec:order.getProbNodes(NodeType.DECISION)){
			    Node decNode = dec.getNode();
				List<Node> childrenOfDec = decNode.getChildren();
				for (int i=0;i<childrenOfDec.size();i++){
					Node nodeI = childrenOfDec.get(i);
					for (int j=0;j<childrenOfDec.size();j++){
						Node nodeJ = childrenOfDec.get(j);
						ProbNode probNodeJ = order.getProbNode(nodeJ);
						if ((nodeI!=nodeJ)&&(probNodeJ.getNodeType()==NodeType.DECISION)&&isDescendant(nodeJ,nodeI)){
							linksToRemove.add(orderGraph.getLink(decNode, nodeJ,true));
						}
					}
				}
			}
			for (Link auxLink:linksToRemove){
				orderGraph.removeLink(auxLink);
			}*/
			
			links = orderGraph.getLinks();
			ArrayList<Link> linksToRemove = new ArrayList();
			for (ProbNode dec:order.getProbNodes()){
				    Node decNode = dec.getNode();
					List<Node> childrenOfDec = decNode.getChildren();
					for (int i=0;i<childrenOfDec.size();i++){
						Node nodeI = childrenOfDec.get(i);
						for (int j=0;j<childrenOfDec.size();j++){
							Node nodeJ = childrenOfDec.get(j);
							if ((nodeI!=nodeJ)&&isDescendant(nodeJ,nodeI)){
								linksToRemove.add(orderGraph.getLink(decNode, nodeJ,true));
							}
						}
					}
				}
				for (Link auxLink:linksToRemove){
					orderGraph.removeLink(auxLink);
				}
			System.out.println(order.toString());
		}
	
	
/**
 * @param x
 * @param y
 * @return True if and only if x is a descendant of y
 */
boolean isDescendant(Node x, Node y){
	boolean isDesc = false;
	List<Node> children = y.getChildren();
	int numChildren = children.size();
	if (numChildren==0){
		isDesc = false;
	}
	else{
		for (int i=0;(i<numChildren)&&!isDesc;i++){
			Node auxChild = children.get(i);
			isDesc = (x==auxChild) || isDescendant(x,auxChild);
		}
	}
	return isDesc;
	 
}



}
