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

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmDANTest;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.Intervention;

/**
 * @author manolo
 *
 */
public class VariableEliminationDANTest extends InferenceAlgorithmDANTest {
	

	@Override
	protected void setUp() throws Exception {
		super.setUp();
	}

	/* (non-Javadoc)
	 * @see org.openmarkov.core.inference.InferenceAlgorithmDANTests#buildInferenceAlgorithm(org.openmarkov.core.model.network.ProbNet)
	 */
	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet)
			throws NotEvaluableNetworkException {
		VariableEliminationDAN alg = null;

		//TODO improve accuracy in Mediastinet
		maxError = 0.001;
		
		/*PGMXWriter writer;
		writer = new PGMXWriter();
		try {
			writer.writeProbNet("/home/manolo/probNet.pgmx",probNet);
		} catch (WriterException e1) {
			// TODO Auto-generated catch block
			e1.printStackTrace();
		}*/
		
		try {
			alg = new VariableEliminationDAN(probNet);
		} catch (NonProjectablePotentialException | WrongCriterionException
				| IncompatibleEvidenceException | NodeNotFoundException e) {
			e.printStackTrace();
		}
		return alg;
	}

	
	
	
	
	/*@Test
	public void testSymmetrize(){
		
		ProbNet dan;
		try {
			dan = NetsFactory.buildDatingDAN();
			AsymmetricRecursiveEvaluation asymDan = new AsymmetricRecursiveEvaluation(dan);
			ProbNet symDan = VariableEliminationDAN.symmetrizeNetwork(dan);
			AsymmetricRecursiveEvaluation asymSymDan = new AsymmetricRecursiveEvaluation(symDan);
			assertEquals(asymDan.getGlobalUtility().values[0],asymSymDan.getGlobalUtility().values[0],maxError);
		} catch (NodeNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (WrongCriterionException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (IncompatibleEvidenceException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NodeNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (UnexpectedInferenceException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		
	}*/

}
