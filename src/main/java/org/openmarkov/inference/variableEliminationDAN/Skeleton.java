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
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;

public class Skeleton {
	
	SkeletonNode root;
	
	public SkeletonNode getRoot() {
		return root;
	}

	SkeletonNode sink;
	
	ProbNet probNet;
	
	Set<Node> observable;


	/*public class ComparatorSkeletonConstruction implements Comparator<SkeletonNode>
	{
	    @Override
	    public int compare(SkeletonNode x, SkeletonNode y)
	    {
	        int xDist = x.getDistanceToSink();
	    	int yDist = y.getDistanceToSink();
	    	int result;
	        if (xDist < yDist)
	        {
	            result = -1;
	        }
	        if (xDist > yDist)
	        {
	           result = 1;
	        }
	        else{
	        	result = 0;
	        }
	        return result;
	    }

	}
	*/
	public class OutputElementFindParents {
		Set<Node> releasedDescendants;
		
		public OutputElementFindParents(Node dec, Set<Node> obsDescReleasedDec) {
			decisions = new HashSet<Node>();
			decisions.add(dec);
			releasedDescendants = obsDescReleasedDec;
			
		}

		public Set<Node> getReleasedDescendants() {
			return releasedDescendants;
		}

		Set<Node> decisions;
	}
	
	public Skeleton(ProbNet probNet, PartialOrderDAN order) throws NodeNotFoundException, ProbNodeNotFoundException {
				
		this.probNet = probNet;
		observable = ProbNetOperations.getObservableVariables(probNet);
			
		/*Set<ProbNode> decsWithoutObsDescendant = getDecisionsWithoutObservableDescendants(order);
		
		
		sink = new SkeletonNode(decsWithoutObsDescendant,new HashSet<ProbNode>());*/
		
		//Set<ProbNode> decsWithoutObsDescendant = getDecisionsWithoutObservableDescendants(order);
		
		
		sink = new SkeletonNode(new HashSet<Node>(),new HashSet<Node>());
		
		
		//sink.setDistanceToSink(0);
		
		generateSkeleton();
		
		Set<SkeletonNode> parentless = getParentlessNodes();
		SkeletonNode auxNode = parentless.iterator().next();
		root = new SkeletonNode(new HashSet<Node>(),auxNode.getFuture());
		
		for (SkeletonNode parent:parentless){
			createLink(root,parent);
		}
		//root.setDistanceToSink(auxNode.getDistanceToSink()+1);
		
	
		
	}
	
	private Set<SkeletonNode> getParentlessNodes() {
		Set<SkeletonNode> nodes = getNodes();
		Set<SkeletonNode> parentless;
		parentless = new HashSet<>();
		for (SkeletonNode auxNode:nodes){
			if (auxNode.getParents().size()==0)
			{
				parentless.add(auxNode);
			}
		}
		return parentless;
	}

	public Skeleton(ProbNet probNet) throws NodeNotFoundException, ProbNodeNotFoundException {
		this(probNet,new PartialOrderDAN(probNet));
	}
	
	
	
	

private void generateSkeleton() {
	//We priorize to expand nodes that are closer to the sink node. That guarantees the coalescence is more easily detected.
		//PriorityQueue<SkeletonNode> skNodesToProcess = new PriorityQueue<SkeletonNode>(11,new ComparatorSkeletonConstruction());
		Queue<SkeletonNode> skNodesToProcess = new LinkedList<SkeletonNode>();
		skNodesToProcess.add(sink);
		//int i=0;
	
		while (!skNodesToProcess.isEmpty())
		{
			SkeletonNode nodeToProcess = skNodesToProcess.poll();
			SkeletonNode nodeSameFuture = getNodeToProcessSameFuture(skNodesToProcess,nodeToProcess);
			if (nodeSameFuture==null){
			if (existsDecisionNotInFuture(nodeToProcess)){
	 			Set<OutputElementFindParents> parents = findParents(nodeToProcess,probNet);
		 		for (OutputElementFindParents parent:parents)
		 		{
		 			Set<Node> futureMinusLabel = parent.getReleasedDescendants();
		 			for (Node auxNode:nodeToProcess.getFuture())
		 			{
		 				futureMinusLabel.add(auxNode);
		 			}
		 			SkeletonNode skNode = new SkeletonNode(parent.decisions,futureMinusLabel);
		 			SkeletonNode existingNodeEqualotSkNode = getEqualNodeTo(skNode);
		 			SkeletonNode parentToLink;
		 			if  (existingNodeEqualotSkNode==null){
		 				parentToLink = skNode;
		 				skNodesToProcess.add(parentToLink);
		 			}
		 			else{
		 				parentToLink = existingNodeEqualotSkNode;
		 			}
		 			createLink(parentToLink,nodeToProcess);
		 			//parentToLink.updateDistanceToSinkWithChildren();
		 						
		 		}
		 		//addParentForNodesIdenticalFuture(skNodesToProcess);
	 		
	 			}
			}
			else
			{
				groupNodesSameFuture(skNodesToProcess, nodeToProcess, nodeSameFuture);
			}
			//saveToFile(toStringForGraphviz(),"/home/manolo/skeleton-step-"+i+".dot");
			//i = i+1;
	 	}
	}

/*private void saveToFile(String content,String pathFile){
	DataOutputStream out=null;
		
		try {
			out = new DataOutputStream(
						 new FileOutputStream(pathFile));
		}
		catch (IOException e) {
			System.err.println("Couldn't open: "+pathFile);
			System.exit(-1);
		}
		
		
		
		System.out.print(content);
		try {
			out.writeBytes(content);
		}
		catch (IOException e) {
			System.err.println("Couldn't write in output");
			System.exit(-1);
		}
	}*/

private SkeletonNode getNodeToProcessSameFuture(Queue<SkeletonNode> skNodesToProcess,
		SkeletonNode nodeToProcess) {
		Iterator<SkeletonNode> iter = skNodesToProcess.iterator();
		SkeletonNode nodeSameFuture = null;
		Set<Node> futureNodeToProcess = nodeToProcess.getFuture();
		while (iter.hasNext()&&nodeSameFuture==null)
		{
			SkeletonNode auxNode = iter.next();
			
			if (auxNode.getFuture().equals(futureNodeToProcess))
			{
				nodeSameFuture = auxNode;
			}
				
		}
		return nodeSameFuture;
}

private void groupNodesSameFuture(Queue<SkeletonNode> skNodesToProcess,
		SkeletonNode nodeToProcess, SkeletonNode nodeSameFuture) {
	boolean isArtificialNodeSameFuture=nodeSameFuture.isArtificial();
	boolean isArtificialNodeToProcess=nodeToProcess.isArtificial();
	if (isArtificialNodeSameFuture&&!isArtificialNodeToProcess){
		createLink(nodeSameFuture,nodeToProcess);
		//nodeSameFuture.updateDistanceToSinkWithChildren();
	}
	else if  (!isArtificialNodeSameFuture&&isArtificialNodeToProcess){
		createLink(nodeToProcess,nodeSameFuture);
		//nodeToProcess.updateDistanceToSinkWithChildren();
		skNodesToProcess.add(nodeToProcess);
	}
	else if (!isArtificialNodeSameFuture&&!isArtificialNodeToProcess){
		SkeletonNode artificial = new SkeletonNode(new HashSet<Node>(),nodeToProcess.getFuture(),true);
		createLink(artificial,nodeSameFuture);
		createLink(artificial,nodeToProcess);
		//artificial.updateDistanceToSinkWithChildren();
		skNodesToProcess.add(artificial);
		
	}
	else{//isArtificialNodeSameFuture&&isArtificialNodeToProcess
		Set<SkeletonNode> copyChildrenNodeToProcess = new HashSet<SkeletonNode>();
		copyChildrenNodeToProcess.addAll(nodeToProcess.getChildren());
		for (SkeletonNode child:copyChildrenNodeToProcess){
			removeLink(nodeToProcess,child);
			createLink(nodeSameFuture,child);
		}
		//nodeSameFuture.updateDistanceToSinkWithChildren();
	}
	if (!isArtificialNodeSameFuture)
	{
		skNodesToProcess.remove(nodeSameFuture);
	}
}
		
	
	private SkeletonNode getEqualNodeTo(SkeletonNode skNode) {
			Set<SkeletonNode> visited;
			
			visited = new HashSet<>();
			return auxGetEqualNodeTo(skNode,sink,visited);
	}
	
	
	private static SkeletonNode auxGetEqualNodeTo(SkeletonNode skNode,SkeletonNode sinkToProcess,Set<SkeletonNode> visited)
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



	protected void createLink(SkeletonNode parent,SkeletonNode child) {
			child.addParent(parent);
			parent.addChild(child);
	
	}
	
	protected void removeLink(SkeletonNode parent,SkeletonNode child) {
		child.removeParent(parent);
		parent.removeChild(child);
	}
	
	
	private Set<OutputElementFindParents> findParents(SkeletonNode node, ProbNet probNet) {
		HashMap<Node,Set<Node>> obsDescReleased;
		
		obsDescReleased = new HashMap<>();
		
		Set<Node> futureNode = node.getFuture();
		
		Set<Node> decsNotInFuture = getDecisionsNotInFuture(node,probNet);
		for (Node dec:decsNotInFuture)
		{ 
			Set<Node> auxObsDescReleased = getObservableDescendants(dec);
			auxObsDescReleased.removeAll(futureNode);
			obsDescReleased.put(dec, auxObsDescReleased);
		}
		
		//Remove keys whose released variables are a superset of the corresponding to another key
		ArrayList<Node> keysToRemove = new ArrayList<Node>();
		for (Node dec1:obsDescReleased.keySet()){
			boolean ToRemoveKeyDec1 = false;
			Set<Node> obsDescReleasedDec1 = obsDescReleased.get(dec1);
			int obsDescReleasedDec1Size = obsDescReleasedDec1.size();
			for (Node dec2:obsDescReleased.keySet()){
				if ((dec1!=dec2)&&(!ToRemoveKeyDec1)){
					Set<Node> obsDescReleasedDec2 = obsDescReleased.get(dec2);
					ToRemoveKeyDec1 = (obsDescReleasedDec1.containsAll(obsDescReleasedDec2))
							&&(obsDescReleasedDec2.size()<obsDescReleasedDec1Size);
				}
			}
			if (ToRemoveKeyDec1)
			{
				keysToRemove.add(dec1);
			}
		}
		for (Node dec:keysToRemove)
		{
			obsDescReleased.remove(dec);
		}
		
		//Leave just one key when repeated observable descendant sets
		Set<OutputElementFindParents> output = new HashSet<OutputElementFindParents>();
		for (Node dec:obsDescReleased.keySet()){
			Set<Node> obsDescReleasedDec = obsDescReleased.get(dec);
			boolean isEqualToExisting = false;
			Iterator<OutputElementFindParents> iterOutput = output.iterator();
			while (iterOutput.hasNext()&&!isEqualToExisting)
			{
				OutputElementFindParents auxOutput = iterOutput.next();
				Set<Node> auxReleasedDec = auxOutput.getReleasedDescendants();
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
		List<Node> decisionProbNodes = probNet.getProbNodes(NodeType.DECISION);
		for (int i=0;(i<decisionProbNodes.size())&&!exists;i++)
		{
			exists = !skNode.getFuture().contains(decisionProbNodes.get(i));
		}
		return exists;
	}
	
	private Set<Node> getDecisionsNotInFuture(SkeletonNode skNode,ProbNet probNet){
		Set<Node> decsNotInFuture = new HashSet<>();
		List<Node> decisionProbNodes = probNet.getProbNodes(NodeType.DECISION);
		for (Node dec:decisionProbNodes)
		{
			 if (!skNode.getFuture().contains(dec)){
				 decsNotInFuture.add(dec);
			 }
		}
		return decsNotInFuture;
	}


	private Set<Node> getDecisionsWithoutObservableDescendants(PartialOrderDAN order) {
		
		Set<Node> decisionsWithoutObsDesc = new HashSet<>();
	 	Set<Variable> process = getSinkDecNodesInOrder(order);
	 	for (Variable decToProcess:process){
	 		boolean withoutObsDec = true;
	 		Iterator<Node> iterator = observable.iterator();
	 		Node decProbNode = probNet.getNode(decToProcess);
	 		while (iterator.hasNext()&&withoutObsDec)
	 		{
	 			withoutObsDec = !probNet.existsPath(decProbNode,iterator.next(),true);
	 		}
	 		if (withoutObsDec)
	 		{
	 			decisionsWithoutObsDesc.add(decProbNode);
	 		}
	 	}
	 	return decisionsWithoutObsDesc;
	 	
	}
	
private Set<Node> getObservableDescendants(Node dec) {
		
	Set<Node> obsDescendant = new HashSet<>();
	 		for (Node obs:observable)
	 		{
	 			if (probNet.existsPath(dec,obs,true))
	 			{
					obsDescendant.add(obs);
	 			}
	 		}
	 	return obsDescendant;
	}



	private Set<Variable> getSinkDecNodesInOrder(PartialOrderDAN order) {
		Set<Variable> sink;
		
		sink = new HashSet<>();
		for (Node node:order.getOrder().getNodes()){
	 		List<Node> children = node.getChildren();
			if ((children==null)||(children.size()==0)){
				sink.add(node.getVariable());
			}
	 	}
		return sink;
	}
	
	
	public Set<SkeletonNode> getNodesFromRoot(){
		Set<SkeletonNode> nodes;
		
		nodes = new HashSet<>();
		if (root!=null){
			nodes.add(root);
			nodes.addAll(root.getDescendantNodes());
		}
		return nodes;
		
	}
	
	public Set<SkeletonNode> getNodesFromSink(){
		Set<SkeletonNode> nodes;
		
		nodes = new HashSet<>();
		if (sink!=null){
			nodes.add(sink);
			nodes.addAll(sink.getAscendantNodes());
		}
		return nodes;
		
	}
	
	public Set<SkeletonNode> getNodes(){
		return getNodesFromSink();
	}

	public String toStringForGraphviz() {
		
			String content = null;
			
			content = "digraph G {\n";
			
			content = content + "rankdir=LR\n";
			
			Map<SkeletonNode,Integer> idNode = new Hashtable<SkeletonNode,Integer>();
			Set<SkeletonNode> nodes = this.getNodes();
			int i = 0;
			for (SkeletonNode skNode:nodes){
				idNode.put(skNode, i);
				String strProbNodes;
				
				if (skNode.getProbNodes().size()>0){
					strProbNodes = skNode.getStrProbNodes();
				}
				else{
					strProbNodes = "OD";
				}
				content = content + i+" [label=\""+strProbNodes+"\",shape="+skNode.toStringShapeForGraphviz()+"];\n";
				i = i + 1;
			}
		
			
			for (SkeletonNode node:nodes)
			{
				int nodeIdNode = idNode.get(node);
				for (SkeletonNode child:node.getChildren())
				{
					content = content + nodeIdNode+"->"+idNode.get(child)+"\n";
				}
			}
			
			content = content + "}\n";
			return content;
	}

}
