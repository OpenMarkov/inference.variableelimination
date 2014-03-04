package org.openmarkov.inference.variableEliminationDAN;

import java.util.ArrayList;
import java.util.HashSet;

import org.openmarkov.core.model.network.ProbNode;

class SkeletonNode {
	
	
	public SkeletonNode(HashSet<ProbNode> decsWithoutObsDescendant, HashSet<ProbNode> futureMinusProbNodes) {
		this.probNodes = decsWithoutObsDescendant;
		this.futureMinusProbNodes =  futureMinusProbNodes;
		children = new HashSet<>();
		parents = new HashSet<>();
	}
	public HashSet<ProbNode> getProbNodes() {
		return probNodes;
	}
	public HashSet<SkeletonNode> getChildren() {
		return children;
	}
	
	public HashSet<SkeletonNode> getParents() {
		return parents;
	}
	HashSet<ProbNode> probNodes;
	HashSet<SkeletonNode> children;
	HashSet<ProbNode> futureMinusProbNodes;
	private HashSet<SkeletonNode> parents;
	
	public HashSet<ProbNode> getFuture(){
		HashSet<ProbNode> future;
		
		future = new HashSet<>();
		future.addAll(probNodes);
		future.addAll(futureMinusProbNodes);
		return future;
		
	}
	public void addParent(SkeletonNode parent) {
		parents.add(parent);
		
	}
	public void addChild(SkeletonNode child) {
		children.add(child);
	}
	
	public boolean isEqualNode(SkeletonNode node){
		return (equals(probNodes.equals(node.getProbNodes()))&&equals(futureMinusProbNodes.equals(node.getFutureMinusProbNodes())));
	}
	private HashSet<ProbNode> getFutureMinusProbNodes() {
		return futureMinusProbNodes;
	}
}