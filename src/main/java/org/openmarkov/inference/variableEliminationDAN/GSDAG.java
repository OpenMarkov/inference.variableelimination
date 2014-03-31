package org.openmarkov.inference.variableEliminationDAN;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Queue;
import java.util.Set;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.inference.variableEliminationDAN.GSDAGNode.GSDAGNodeType;

public class GSDAG extends Skeleton{
	
	public GSDAG(ProbNet probNet) throws NodeNotFoundException, ProbNodeNotFoundException {
		super(probNet);
		
		//SkeletonTest.saveToFile(this.toStringForGraphviz(),"/home/manolo/skeleton.dot");
		
		convertSkeletonNodesToGSDAGNodes();
		
		addChanceVariablesToGSDAG();
		
		//SkeletonTest.saveToFile(this.toStringForGraphviz(),"/home/manolo/gsdag.dot");
	}

	/**
	 * 
	 */
	private void convertSkeletonNodesToGSDAGNodes() {
		// TODO Auto-generated method stub
		Set<SkeletonNode> skNodes = getNodes();
		
		for (SkeletonNode auxSkNode:skNodes)
		{
				GSDAGNode newGSDAGNode = convertSkNodeToGSDAGNode(auxSkNode);
				if  (auxSkNode==this.root){
					root = newGSDAGNode;
				}
				else if (auxSkNode == this.sink){
					sink = newGSDAGNode;
				}
		}
	}

	private void addChanceVariablesToGSDAG() {
		Queue<GSDAGNode> skNodesToProcess;
		skNodesToProcess = new LinkedList<>();
		skNodesToProcess.add((GSDAGNode) root);
		
		while (!skNodesToProcess.isEmpty())
		{
			GSDAGNode nodeToProcess = skNodesToProcess.poll();
			Set<Node> nodeToProcessFuture = nodeToProcess.getFuture();
			Set<Node> nodeToProcessFutureMinusProbNodes = nodeToProcess.getFutureMinusProbNodes();
			Set<Node> nodeToProcessProbNodes = nodeToProcess.getProbNodes();
			HashSet<SkeletonNode> copyChildren = new HashSet<SkeletonNode>();
			
			copyChildren.addAll(nodeToProcess.getChildren());
			for (SkeletonNode child:copyChildren){
				if (nodeToProcess.getType()!=GSDAGNodeType.CHANCE){
					Set<Node> released = new HashSet<>();
					released.addAll(nodeToProcessFuture);
					released.removeAll(nodeToProcessProbNodes);
					released.removeAll(child.getFuture());
					if (released.size()>0){
						Set<Node> newNodeFutureMinusLabel = new HashSet<>();
						newNodeFutureMinusLabel.addAll(nodeToProcessFutureMinusProbNodes);
						newNodeFutureMinusLabel.removeAll(released);
						GSDAGNode newNode = new GSDAGNode(released,newNodeFutureMinusLabel);
						createLink(nodeToProcess,newNode);
						createLink(newNode,child);
						newNode.setType(GSDAGNodeType.CHANCE);
						removeLink(nodeToProcess,child);
					}
				}
				skNodesToProcess.add((GSDAGNode) child);
				
			}
				
			}
		//Place never observed variables
		List<Node> neverObserved = ProbNetOperations.getNeverObservedVariables(probNet);
		if (!neverObserved.isEmpty())
		{
			Set<Node> setNeverObserved = new HashSet<>();
			setNeverObserved.addAll(neverObserved);
			for (SkeletonNode auxNode:this.getNodes()){
				if (auxNode!=sink){
					auxNode.getFutureMinusProbNodes().addAll(setNeverObserved);
				}
			}
			GSDAGNode neverObsNode = new GSDAGNode(setNeverObserved,new HashSet<Node>());
			neverObsNode.setType(GSDAGNodeType.CHANCE);
			Set<SkeletonNode> copyParentsSink = new HashSet<>();
			copyParentsSink.addAll(sink.getParents());
			for (SkeletonNode auxNode:copyParentsSink){
				this.removeLink(auxNode, sink);
				this.createLink(auxNode, neverObsNode);
			}
			this.createLink(neverObsNode, sink);
		}
		
		//Place always observed variables
		Set<Node> alwaysObserved = new HashSet<>();
		alwaysObserved.addAll(ProbNetOperations.getAlwaysObservedVariables(probNet));
		if (!alwaysObserved.isEmpty())
		{
			Set<Node> alwaysObsFutureMinusProbNodes = new HashSet<>();
			alwaysObsFutureMinusProbNodes.addAll(root.children.iterator().next().getFuture());
			GSDAGNode alwaysObsNode = new GSDAGNode(alwaysObserved,alwaysObsFutureMinusProbNodes);
			alwaysObsNode.setType(GSDAGNodeType.CHANCE);
			Set<SkeletonNode> copyChildrenRoot = new HashSet<>();
			copyChildrenRoot.addAll(root.getChildren());
			for (SkeletonNode auxNode:copyChildrenRoot){
				this.removeLink(root,auxNode);
				this.createLink(alwaysObsNode,auxNode);
			}
			this.createLink(root,alwaysObsNode);
		}
			
		}

	private GSDAGNode convertSkNodeToGSDAGNode(SkeletonNode node) {
		GSDAGNode newNode;
		
		newNode = new GSDAGNode(node.getProbNodes(),node.getFutureMinusProbNodes());
		
		Set<SkeletonNode> copyParents = new HashSet<>();
		copyParents.addAll(node.getParents());
		for (SkeletonNode parent:copyParents){
			this.removeLink(parent, node);
			this.createLink(parent, newNode);
		}
		Set<SkeletonNode> copyChildren = new HashSet<>();
		copyChildren.addAll(node.getChildren());
		for (SkeletonNode child:copyChildren){
			this.removeLink(node,child);
			this.createLink(newNode, child);
		}
		
		newNode.setType(node.isArtificial()?GSDAGNodeType.BRANCH:GSDAGNodeType.DECISION);
		
		return newNode;
	}
		
}
