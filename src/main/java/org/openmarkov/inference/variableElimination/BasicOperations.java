package org.openmarkov.inference.variableElimination;

import org.openmarkov.core.model.network.ProbNet;

public class BasicOperations {
	
	/**
	 * @param network
	 * @param keepComponentsSuperValueNodes
	 * @return A copy of a network where all the utility nodes have been removed and it has been added a utility node with the utility function of the terminal super value node in the input network.
	 * The parents of that utility node are the functional predecessors in the input network.
	 * If parameter 'keepComponentsSuperValues' is true then we do the same with every utility node in the input network.
	 */
	public static ProbNet obtainCopyByReducingSuperValueNodes(ProbNet network,boolean keepComponentsSuperValueNodes){
		return null;
	}

}
