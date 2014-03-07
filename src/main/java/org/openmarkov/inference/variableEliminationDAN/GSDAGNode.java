package org.openmarkov.inference.variableEliminationDAN;

import java.util.Set;

import org.openmarkov.core.model.network.MarkovDecisionNetwork;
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
	
	/**
	 * @return
	 */
	public String toStringShapeForGraphviz() {
		String string = null;
		switch (type){
		case DECISION:
			string = "decision";
			break;
		case CHANCE:
			string = "ellipse";
			break;
		case BRANCH:
			string = "diamond";
			break;
		}
		return string;
	}
	
	MarkovDecisionNetwork potentials;

}
