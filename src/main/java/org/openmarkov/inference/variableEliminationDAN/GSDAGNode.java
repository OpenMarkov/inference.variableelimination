package org.openmarkov.inference.variableEliminationDAN;

import java.util.Set;

import org.openmarkov.core.model.network.ProbNode;

public class GSDAGNode extends SkeletonNode {
	
	
	public enum GSDAGNodeType {
			CHANCE,DECISION,BRANCH;
	}

	GSDAGNodeType type;

	public GSDAGNodeType getType() {
		return type;
	}

	public void setType(GSDAGNodeType type) {
		this.type = type;
	}

	public GSDAGNode(Set<ProbNode> decsWithoutObsDescendant, Set<ProbNode> futureMinusProbNodes) {
		super(decsWithoutObsDescendant, futureMinusProbNodes);
		// TODO Auto-generated constructor stub
	}

}
