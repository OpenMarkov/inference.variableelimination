/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/
package org.openmarkov.inference.variableEliminationDAN;

import static org.junit.Assert.assertEquals;

import org.junit.Test;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmDANTests;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * @author manolo
 *
 */
public class VariableEliminationDANTest extends InferenceAlgorithmDANTests {
	
/*	@Test
	public void testVariableEliminationDAN() throws NodeNotFoundException, ProbNodeNotFoundException, NotEvaluableNetworkException {
		
		ProbNet dan = NetsFactory.buildDecideTestDAN();
		//ProbNet dan = NetsFactory.buildDiabetesDAN();
		//ProbNet dan = NetsFactory.buildThreePhasesOfTestsDAN();
		//ProbNet dan = NetsFactory.buildTwoPhasesOfTestsDAN(2);
		//ProbNet dan = NetsFactory.buildNTestsDAN(3);
		//ProbNet dan = NetsFactory.buildDatingDAN();
	
		//PartialOrderDAN order = new PartialOrderDAN(dan);
		
		//saveToFile(order.toStringForGraphviz(),"/home/manolo/partialorder.dot");
		
		//Skeleton skeleton = new Skeleton(dan,order);
		
		try {
			VariableEliminationDAN ve = new VariableEliminationDAN(dan);
		} catch (NonProjectablePotentialException | WrongCriterionException | IncompatibleEvidenceException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
		
		
	}*/

	/* (non-Javadoc)
	 * @see org.openmarkov.core.inference.InferenceAlgorithmDANTests#buildInferenceAlgorithm(org.openmarkov.core.model.network.ProbNet)
	 */
	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet)
			throws NotEvaluableNetworkException {
		VariableEliminationDAN alg = null;
		try {
			alg = new VariableEliminationDAN(probNet);
		} catch (NonProjectablePotentialException | WrongCriterionException
				| IncompatibleEvidenceException | ProbNodeNotFoundException e) {
			e.printStackTrace();
		}
		return alg;
	}

}
