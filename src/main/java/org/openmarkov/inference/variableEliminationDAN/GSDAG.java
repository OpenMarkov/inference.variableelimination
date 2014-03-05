package org.openmarkov.inference.variableEliminationDAN;

import java.util.HashSet;
import java.util.PriorityQueue;
import java.util.Set;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.inference.variableEliminationDAN.GSDAGNode.GSDAGNodeType;

public class GSDAG extends Skeleton{
	
	public GSDAG(ProbNet probNet) throws NodeNotFoundException, ProbNodeNotFoundException {
		super(probNet);
		
		convertSkeletonToGSDAG();
	}

	private void convertSkeletonToGSDAG() {
			

		PriorityQueue<SkeletonNode> skNodesToProcess;
		skNodesToProcess = new PriorityQueue<>();
		skNodesToProcess.add(root);
		
		while (!skNodesToProcess.isEmpty())
		{
			SkeletonNode nodeToProcess = skNodesToProcess.poll();
			Set<ProbNode> nodeToProcessFuture = nodeToProcess.getFuture();
			for (SkeletonNode child:nodeToProcess.getChildren()){
				Set<ProbNode> released = new HashSet<>();
				released.addAll(nodeToProcessFuture);
				released.removeAll(child.getFuture());
				if (released.size()>0){
					Set<ProbNode> newNodeFutureMinusLabel = new HashSet<>();
					newNodeFutureMinusLabel.addAll(nodeToProcessFuture);
					newNodeFutureMinusLabel.removeAll(released);
					GSDAGNode newNode = new GSDAGNode(released,newNodeFutureMinusLabel);
					createLink(newNode,child);
					newNode.setDistanceToSink(child.getDistanceToSink()+1);
					newNode.setType(GSDAGNodeType.CHANCE);
					createLink(nodeToProcess,newNode);
					removeLink(nodeToProcess,child);
				}
				
			}
			GSDAGNode newNodeToProcess = convertSkNodeToGSDAGNode(nodeToProcess);
			newNodeToProcess.updateDistanceToSinkWithChildren();
			newNodeToProcess.setType(newNodeToProcess.isArtificial()?GSDAGNodeType.BRANCH:GSDAGNodeType.DECISION);
				
			}
			
		}
 //TODO Implement
	private GSDAGNode convertSkNodeToGSDAGNode(SkeletonNode node) {
		GSDAGNode newNode;
		
		newNode = new GSDAGNode(node.getProbNodes(),node.getFutureMinusProbNodes());
		
		return newNode;
	}
		
}
