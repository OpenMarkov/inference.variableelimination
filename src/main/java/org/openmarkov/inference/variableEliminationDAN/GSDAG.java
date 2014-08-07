package org.openmarkov.inference.variableEliminationDAN;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.inference.variableEliminationDAN.GSDAGNode.GSDAGNodeType;

public class GSDAG extends Skeleton{
	
	public GSDAG(ProbNet probNet) throws NodeNotFoundException, NodeNotFoundException {
		super(probNet);
		
		convertSkeletonNodesToGSDAGNodes();
		
		addChanceVariablesToGSDAG();
		
		groupConsecutiveEqualTypeNodes();
	}

	private void groupConsecutiveEqualTypeNodes() {
		Set<SkeletonNode> nodes = this.getNodes();
		
		for (SkeletonNode node:nodes){
			GSDAGNode gsNode = (GSDAGNode)node;
			if (node.getChildren().size()==1){
				GSDAGNode gsChild = (GSDAGNode) gsNode.children.iterator().next();
				if ((gsNode.type == gsChild.type)&&(gsChild.parents.size()==1)){
					gsNode.nodes.addAll(gsChild.getNodes());
					gsNode.futureMinusNodes.removeAll(gsChild.getNodes());
					Set<SkeletonNode> childrenGSChild = new HashSet<>();
					childrenGSChild.addAll(gsChild.getChildren());
					for (SkeletonNode auxChild: childrenGSChild){
						this.removeLink(gsChild, auxChild);
						this.createLink(gsNode, auxChild);
					}
					this.removeLink(gsNode, gsChild);
					
				}
			}
		}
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
			Set<Node> nodeToProcessFutureMinusNodes = nodeToProcess.getFutureMinusNodes();
			Set<Node> nodeToProcessNodes = nodeToProcess.getNodes();
			HashSet<SkeletonNode> copyChildren = new HashSet<SkeletonNode>();
			
			copyChildren.addAll(nodeToProcess.getChildren());
			for (SkeletonNode child:copyChildren){
				if (nodeToProcess.getType()!=GSDAGNodeType.CHANCE){
					Set<Node> released = new HashSet<>();
					released.addAll(nodeToProcessFuture);
					released.removeAll(nodeToProcessNodes);
					released.removeAll(child.getFuture());
					if (released.size()>0){
						Set<Node> newNodeFutureMinusLabel = new HashSet<>();
						newNodeFutureMinusLabel.addAll(nodeToProcessFutureMinusNodes);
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
					auxNode.getFutureMinusNodes().addAll(setNeverObserved);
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
			Set<Node> alwaysObsFutureMinusNodes = new HashSet<>();
			alwaysObsFutureMinusNodes.addAll(root.children.iterator().next().getFuture());
			GSDAGNode alwaysObsNode = new GSDAGNode(alwaysObserved,alwaysObsFutureMinusNodes);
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
		
		newNode = new GSDAGNode(node.getNodes(),node.getFutureMinusNodes());
		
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
