package org.openmarkov.inference.variableEliminationDAN;

import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;

import java.util.ArrayList;
import java.util.List;

public class Skeleton {
	
	SkeletonNode root;
	
	private class SkeletonNode {
		
		ArrayList<ProbNode> nodes;
		ArrayList<SkeletonNode> children;
		
		
		
	}
	
	

	public Skeleton(ProbNet probNet, PartialTemporalOrder order) {
		
		ArrayList<ProbNode> decsWithoutObsDescendant = getDecisionsWithoutObservableDescendants(probNet,order);
		
		
		
		
	}


//TODO Finish the implementation
	private ArrayList<ProbNode> getDecisionsWithoutObservableDescendants(ProbNet probNet, PartialTemporalOrder order) {
		
		boolean emptyProcess = false;
		ArrayList<ProbNode> decisionsWithoutObsDesc = new ArrayList<>();
	 	ArrayList<ProbNode> process = getSinkDecNodesInOrder(order);
	 	while(!process.isEmpty()){
	 		
	 		
	 		
	 	}
		return process;
	 	
		
	}



	private ArrayList<ProbNode> getSinkDecNodesInOrder(PartialTemporalOrder order) {
		ArrayList<ProbNode> sink;
		
		sink = new ArrayList<>();
		for (ProbNode node:order.getOrder().getProbNodes()){
	 		List<Node> children = node.getNode().getChildren();
			if ((children==null)||(children.size()==0)){
				sink.add(node);
			}
	 	}
		return sink;
	}

}
