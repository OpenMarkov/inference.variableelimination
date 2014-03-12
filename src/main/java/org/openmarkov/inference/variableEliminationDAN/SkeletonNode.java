/*
 * Copyright 2011 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableEliminationDAN;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import org.openmarkov.core.model.network.ProbNode;

class SkeletonNode {
	
	
	private boolean artificial;

	public SkeletonNode(Set<ProbNode> decsWithoutObsDescendant, Set<ProbNode> futureMinusProbNodes) {
		this( decsWithoutObsDescendant, futureMinusProbNodes,false);
	}
	
	public SkeletonNode(Set<ProbNode> decsWithoutObsDescendant, Set<ProbNode> futureMinusProbNodes,boolean artificial) {
		this.probNodes = decsWithoutObsDescendant;
		this.futureMinusProbNodes =  futureMinusProbNodes;
		children = new HashSet<>();
		parents = new HashSet<>();
		this.artificial = artificial;
	}
	
	public Set<ProbNode> getProbNodes() {
		return probNodes;
	}
	
	public boolean hasEmptyProbNodes(){
		return probNodes.size()==0;
	}
	public Set<SkeletonNode> getChildren() {
		return children;
	}
	
	public Set<SkeletonNode> getParents() {
		return parents;
	}
	Set<ProbNode> probNodes;
	Set<SkeletonNode> children;
	Set<ProbNode> futureMinusProbNodes;
	private Set<SkeletonNode> parents;
	//private int distanceToSink;
	
	/*public int getDistanceToSink() {
		return distanceToSink;
	}*/

	public Set<ProbNode> getFuture(){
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
	
	public void removeParent(SkeletonNode parent) {
		parents.remove(parent);
		
	}
	public void removeChild(SkeletonNode child) {
		children.remove(child);
	}
	
	public boolean isEqualNode(SkeletonNode node){
		return probNodes.equals(node.getProbNodes())&&futureMinusProbNodes.equals(node.getFutureMinusProbNodes());
	}
	protected Set<ProbNode> getFutureMinusProbNodes() {
		return futureMinusProbNodes;
	}
	
	public Set<SkeletonNode> getDescendantNodes(){
		
		Set<SkeletonNode> desc = new HashSet<SkeletonNode>();
		
		for (SkeletonNode child:children){
			desc.add(child);
			Set<SkeletonNode> auxDescChild = child.getDescendantNodes();
			for (SkeletonNode auxDesc:auxDescChild){
				desc.add(auxDesc);
			}
		}
		return desc;
		
	}
	
public Set<SkeletonNode> getAscendantNodes(){
		
		Set<SkeletonNode> asc = new HashSet<SkeletonNode>();
		
		for (SkeletonNode parent:parents){
			asc.add(parent);
			Set<SkeletonNode> auxAscParent = parent.getAscendantNodes();
			for (SkeletonNode auxAsc:auxAscParent){
				asc.add(auxAsc);
			}
		}
		return asc;
		
	}
	
	public String getStrProbNodes() {
		String str = "";
		Iterator<ProbNode> iter = probNodes.iterator();
		while (iter.hasNext()){
			str = str + iter.next().getVariable();
			if (iter.hasNext()){
				str = str + ",";
			}
		}
		return str;
		
	}
	
	/**
	 * @return An artificial node is a node without probNodes. It can be a source or sink node, or a branch node.
	 */
	public boolean isArtificial(){
		return artificial;
	}

	/**
	 * @return
	 */
	public String toStringShapeForGraphviz() {
		return "decision";
	}

	/*public void setDistanceToSink(int i) {
		distanceToSink = i;
		
	}*/

	/*void updateDistanceToSinkWithChildren() {
		int minDistChild=Integer.MAX_VALUE;
		
		for (SkeletonNode child:children){
			minDistChild = Math.min(minDistChild, child.getDistanceToSink());
		}
		distanceToSink = 1+minDistChild;
		
		
		
	}*/
}