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

import org.openmarkov.core.model.network.Node;

class SkeletonNode {
	
	
	private boolean artificial;

	public SkeletonNode(Set<Node> decsWithoutObsDescendant, Set<Node> futureMinusNodes) {
		this( decsWithoutObsDescendant, futureMinusNodes,false);
	}
	
	public SkeletonNode(Set<Node> decsWithoutObsDescendant, Set<Node> futureMinusNodes,boolean artificial) {
		this.nodes = decsWithoutObsDescendant;
		this.futureMinusNodes =  futureMinusNodes;
		children = new HashSet<>();
		parents = new HashSet<>();
		this.artificial = artificial;
	}
	
	public Set<Node> getNodes() {
		return nodes;
	}
	
	public boolean hasEmptyNodes(){
		return nodes.size()==0;
	}
	public Set<SkeletonNode> getChildren() {
		return children;
	}
	
	public Set<SkeletonNode> getParents() {
		return parents;
	}
	Set<Node> nodes;
	Set<SkeletonNode> children;
	Set<Node> futureMinusNodes;
	private Set<SkeletonNode> parents;
	//private int distanceToSink;
	
	/*public int getDistanceToSink() {
		return distanceToSink;
	}*/

	public Set<Node> getFuture(){
		HashSet<Node> future;
		
		future = new HashSet<>();
		future.addAll(nodes);
		future.addAll(futureMinusNodes);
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
		return nodes.equals(node.getNodes())&&futureMinusNodes.equals(node.getFutureMinusNodes());
	}
	protected Set<Node> getFutureMinusNodes() {
		return futureMinusNodes;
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
	
	public String getStrNodes() {
		String str = "";
		Iterator<Node> iter = nodes.iterator();
		while (iter.hasNext()){
			str = str + iter.next().getVariable();
			if (iter.hasNext()){
				str = str + ",";
			}
		}
		return str;
		
	}
	
	/**
	 * @return An artificial node is a node without nodes. It can be a source or sink node, or a branch node.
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
	
	
	public String toStringNodes(){
		String str = "";
		Object[] arrayNodes = nodes.toArray();
		for (int i = 0; i< arrayNodes.length ;i++){
			str = str + arrayNodes[i];
			if (i<arrayNodes.length-1){
				str = str + ", ";
			}
		}
		return str;
	}
}