/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/
package org.openmarkov.inference.variableEliminationDAN;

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
	
	public PartialTemporalOrder(ProbNet probNet) throws ProbNodeNotFoundException{
		
		order = probNet.copy();
		
		//Only keep chance and decision nodes
		for (ProbNode auxNode:order.getProbNodes()){
			//order.getGraph().removeLinks(auxNode.getNode());
			NodeType auxType = auxNode.getNodeType();
			if ((auxType!=NodeType.CHANCE)&&(auxType!=NodeType.DECISION)){
				order.removeProbNode(auxNode);
			}
		}
		
		List<Link> links = order.getGraph().getLinks();
		
		//Add links from the revealed variable to the decisions that are children of the revealing decision
		for (Link link:links){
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
		}
			
		//TODO Reduce the partial order relation to its Hasse diagram
		
		System.out.println(order.toString());
				
		
	}
	
	

}
