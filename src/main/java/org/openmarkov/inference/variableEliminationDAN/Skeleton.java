package org.openmarkov.inference.variableEliminationDAN;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;

public class Skeleton {
	
	SkeletonNode root;
	
	SkeletonNode sink;
	
	ProbNet probNet;
	
	HashSet<ProbNode> observable;
	
	public class OutputElementFindParents {
		HashSet<ProbNode> releasedDescendants;
		
		public OutputElementFindParents(ProbNode dec, HashSet<ProbNode> obsDescReleasedDec) {
			decisions = new HashSet<ProbNode>();
			decisions.add(dec);
			releasedDescendants = obsDescReleasedDec;
			
		}

		public HashSet<ProbNode> getReleasedDescendants() {
			return releasedDescendants;
		}

		HashSet<ProbNode> decisions;
	}
	
	public Skeleton(ProbNet probNet, PartialOrderDAN order) throws NodeNotFoundException, ProbNodeNotFoundException {
				
		this.probNet = probNet;
		observable = ProbNetOperations.getObservableVariables(probNet);
			
		HashSet<ProbNode> decsWithoutObsDescendant = getDecisionsWithoutObservableDescendants(order);
		
		sink = new SkeletonNode(decsWithoutObsDescendant,new HashSet<ProbNode>());
		
		generateSkeleton();
		
	}
	
	

private void generateSkeleton() {
	
		ConcurrentLinkedQueue<SkeletonNode> skNodesToProcess = new ConcurrentLinkedQueue<>();
		skNodesToProcess.add(sink);
	
		while (!skNodesToProcess.isEmpty())
		{
			SkeletonNode nodeToProcess = skNodesToProcess.poll();
			if (existsDecisionNotInFuture(nodeToProcess)){
	 			HashSet<OutputElementFindParents> parents = findParents(nodeToProcess,probNet);
		 		for (OutputElementFindParents parent:parents)
		 		{
		 			HashSet<ProbNode> futureMinusLabel = parent.getReleasedDescendants();
		 			for (ProbNode auxNode:nodeToProcess.getFuture())
		 			{
		 				futureMinusLabel.add(auxNode);
		 			}
		 			SkeletonNode skNode = new SkeletonNode(parent.decisions,futureMinusLabel);
		 			SkeletonNode existingNodeEqualotSkNode = getEqualNodeTo(skNode);
		 			SkeletonNode parentToLink = (existingNodeEqualotSkNode==null)?skNode:existingNodeEqualotSkNode;
		 			createLink(nodeToProcess,parentToLink);
		 						
		 		}
	 		
	 		}
	 	}
	}
		
	private SkeletonNode getEqualNodeTo(SkeletonNode skNode) {
			HashSet<SkeletonNode> visited;
			
			visited = new HashSet<>();
			return auxGetEqualNodeTo(skNode,sink,visited);
	}
	
	
	private static SkeletonNode auxGetEqualNodeTo(SkeletonNode skNode,SkeletonNode sinkToProcess,HashSet<SkeletonNode> visited)
	{
		boolean areEquals;
		areEquals = false;
		SkeletonNode equalNode = null;
		
		visited.add(sinkToProcess);
		if (skNode.isEqualNode(sinkToProcess))
		{
			areEquals = true;
			equalNode = sinkToProcess;
		}
		else{
			Iterator<SkeletonNode> iterParent = sinkToProcess.getParents().iterator();
			while (iterParent.hasNext()&&!areEquals)
			{
				SkeletonNode auxParent = iterParent.next();
				if (!visited.contains(auxParent))
				{
					equalNode = auxGetEqualNodeTo(skNode,auxParent,visited);
				}
				areEquals = equalNode!=null;
			}
		}
		return equalNode;
	}



	private void createLink(SkeletonNode nodeToProcess, SkeletonNode parentToLink) {
			nodeToProcess.addParent(parentToLink);
			parentToLink.addChild(nodeToProcess);
	
	}

	
	private HashSet<OutputElementFindParents> findParents(SkeletonNode node, ProbNet probNet) {
		HashMap<ProbNode,HashSet<ProbNode>> obsDescReleased;
		
		obsDescReleased = new HashMap<>();
		
		HashSet<ProbNode> futureNode = node.getFuture();
		
		HashSet<ProbNode> decsNotInFuture = getDecisionsNotInFuture(node,probNet);
		for (ProbNode dec:decsNotInFuture)
		{ 
			HashSet<ProbNode> auxObsDescReleased = getObservableDescendants(dec);
			auxObsDescReleased.removeAll(futureNode);
			obsDescReleased.put(dec, auxObsDescReleased);
		}
		
		//Remove keys whose released variables are a superset of the corresponding to another key
		ArrayList<ProbNode> keysToRemove = new ArrayList<ProbNode>();
		for (ProbNode dec1:obsDescReleased.keySet()){
			boolean ToRemoveKeyDec1 = false;
			HashSet<ProbNode> obsDescReleasedDec1 = obsDescReleased.get(dec1);
			int obsDescReleasedDec1Size = obsDescReleasedDec1.size();
			for (ProbNode dec2:obsDescReleased.keySet()){
				if ((dec1!=dec2)&&(!ToRemoveKeyDec1)){
					HashSet<ProbNode> obsDescReleasedDec2 = obsDescReleased.get(dec2);
					ToRemoveKeyDec1 = (obsDescReleasedDec1.containsAll(obsDescReleasedDec2))
							&&(obsDescReleasedDec2.size()<obsDescReleasedDec1Size);
				}
			}
			if (ToRemoveKeyDec1)
			{
				keysToRemove.add(dec1);
			}
		}
		for (ProbNode dec:keysToRemove)
		{
			obsDescReleased.remove(dec);
		}
		
		//Leave just one key when repeated observable descendant sets
		HashSet<OutputElementFindParents> output = new HashSet<OutputElementFindParents>();
		for (ProbNode dec:obsDescReleased.keySet()){
			HashSet<ProbNode> obsDescReleasedDec = obsDescReleased.get(dec);
			boolean isEqualToExisting = false;
			Iterator<OutputElementFindParents> iterOutput = output.iterator();
			while (iterOutput.hasNext()&&!isEqualToExisting)
			{
				OutputElementFindParents auxOutput = iterOutput.next();
				HashSet<ProbNode> auxReleasedDec = auxOutput.getReleasedDescendants();
				if (auxReleasedDec.equals(obsDescReleasedDec))
				{
					auxOutput.decisions.add(dec);
				}
			}
			if (!isEqualToExisting){
				output.add(new OutputElementFindParents(dec,obsDescReleasedDec));
			}
		}
		return output;
			
}


	private boolean existsDecisionNotInFuture(SkeletonNode skNode) {
		boolean exists = false;
		List<ProbNode> decisionProbNodes = probNet.getProbNodes(NodeType.DECISION);
		for (int i=0;(i<decisionProbNodes.size())&&!exists;i++)
		{
			exists = !skNode.getFuture().contains(decisionProbNodes.get(i));
		}
		return exists;
	}
	
	private HashSet<ProbNode> getDecisionsNotInFuture(SkeletonNode skNode,ProbNet probNet){
		HashSet<ProbNode> decsNotInFuture = new HashSet<>();
		List<ProbNode> decisionProbNodes = probNet.getProbNodes(NodeType.DECISION);
		for (ProbNode dec:decisionProbNodes)
		{
			 if (!skNode.getFuture().contains(dec)){
				 decsNotInFuture.add(dec);
			 }
		}
		return decsNotInFuture;
	}


	private HashSet<ProbNode> getDecisionsWithoutObservableDescendants(PartialOrderDAN order) {
		
		HashSet<ProbNode> decisionsWithoutObsDesc = new HashSet<>();
	 	HashSet<ProbNode> process = getSinkDecNodesInOrder(order);
	 	for (ProbNode decToProcess:process){
	 		boolean withoutObsDec = true;
	 		Iterator<ProbNode> iterator = observable.iterator();
	 		while (iterator.hasNext()&&withoutObsDec)
	 		{
	 			withoutObsDec = probNet.existsPath(decToProcess,iterator.next(),true);
	 		}
	 		if (withoutObsDec)
	 		{
	 			decisionsWithoutObsDesc.add(decToProcess);
	 		}
	 	}
	 	return decisionsWithoutObsDesc;
	 	
	}
	
private HashSet<ProbNode> getObservableDescendants(ProbNode dec) {
		
	HashSet<ProbNode> obsDescendant = new HashSet<>();
	 		for (ProbNode obs:observable)
	 		{
	 			if (probNet.existsPath(dec,obs,true))
	 			{
					obsDescendant.add(obs);
	 			}
	 		}
	 	return obsDescendant;
	}



	private HashSet<ProbNode> getSinkDecNodesInOrder(PartialOrderDAN order) {
		HashSet<ProbNode> sink;
		
		sink = new HashSet<>();
		for (ProbNode node:order.getOrder().getProbNodes()){
	 		List<Node> children = node.getNode().getChildren();
			if ((children==null)||(children.size()==0)){
				sink.add(node);
			}
	 	}
		return sink;
	}

}
