/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableEliminationDAN;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.variableElimination.VariableElimination;

/**
 * @author mluque
 *
 */
public class VariableEliminationDAN extends VariableElimination {

	/**
	 * @param probNet
	 * @throws NotEvaluableNetworkException
	 * @throws ProbNodeNotFoundException 
	 */
	public VariableEliminationDAN(ProbNet probNet)
			throws NotEvaluableNetworkException, ProbNodeNotFoundException {
		super(probNet);
		PartialOrderDAN order = null;
		try {
			order = new PartialOrderDAN(probNet);
		} catch (NodeNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		try {
			Skeleton skeleton = new Skeleton(probNet,order);
		} catch (NodeNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

}
