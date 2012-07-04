/*
 * Copyright 2011 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

/** @author mluque */
import static org.junit.Assert.*;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class VariableEliminationTests {

	private final double maxError = 1E-6;

	static double prevalence = 0.91;

	static double sensitivity = 0.95;
	static double specificity = 0.8;

	// Bayesian network with two nodes (X and Y) and a link X -> Y
	ProbNet probNetXY;
	// Bayesian network with three nodes (A, B and C) and two links A -> B and A
	// -> C
	ProbNet probNetABC;

	private ProbNet iDDiagnosisProblem;
	private ProbNet iDUniformDiagnosisProblem;
	private ProbNet iDDecisionTestProblemWithoutSV;
	private ProbNet iDDecisionTestProblemWithSV;

	private ProbNet probNetXYZ;

	// Initialization
	@Before
	public void setUp() throws Exception {

		probNetXY = NetsFactory.createBayesianNetworkXY(prevalence,
				sensitivity, specificity);
		probNetABC = NetsFactory.createBayesianNetworkABC();
		probNetXYZ = NetsFactory.createBayesianNetworkXYZ(prevalence,
				sensitivity, specificity, 0.86, 0.89);
		iDDiagnosisProblem = NetsFactory
				.createInfluenceDiagramDiagnosisProblem();
		iDUniformDiagnosisProblem = NetsFactory
				.createUniformInfluenceDiagramDiagnosisProblem();
		iDDecisionTestProblemWithoutSV = NetsFactory
				.createInfluenceDiagramDecisionTestProblemWithoutSV(0.07, 0.91,
						0.97);
		iDDecisionTestProblemWithSV = NetsFactory
				.createInfluenceDiagramDecisionTestProblem(0.07, 0.91, 0.97);
	}

	@Test
	public void testAPrioriProbabilitiesProbNetABC()
			throws NotEvaluableNetworkException, ProbNodeNotFoundException {
		// load a simple bayes net
		ProbNet peque;
		peque = probNetABC;

		VariableElimination elimination1 = new VariableElimination(peque);
		Variable variableA = peque.getVariable("A");
		assertNotNull(variableA);
		Variable variableB = peque.getVariable("B");
		assertNotNull(variableB);
		Variable variableC = peque.getVariable("C");
		assertNotNull(variableC);

		// A priori probabilities
		try {
			HashMap<Variable, TablePotential> aPrioriProbabilities;
			aPrioriProbabilities = elimination1.getProbsAndUtilities();
			// test potential probabilities
			TablePotential A = (TablePotential) aPrioriProbabilities
					.get(variableA);
			double[] valuesA = A.values;
			assertEquals(0.8, valuesA[0], maxError);
			assertEquals(0.2, valuesA[1], maxError);
			TablePotential B = (TablePotential) aPrioriProbabilities
					.get(variableB);
			double[] valuesB = B.values;
			assertEquals(0.14, valuesB[0], maxError);
			assertEquals(0.86, valuesB[1], maxError);
			TablePotential C = (TablePotential) aPrioriProbabilities
					.get(variableC);
			double[] valuesC = C.values;
			assertEquals(0.2784, valuesC[0], maxError);
			assertEquals(0.7216, valuesC[1], maxError);
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("testIndividualProbabilitiesEvidenceCase: a priori "
					+ "probabilities with probNetABC");
		}
	}

	/*
	 * public void testsProbNetXY() throws Exception{
	 * 
	 * testAPrioriProbabilitiesProbNetXY();
	 * testAPosterioriProbabilitiesProbNetABC();
	 * 
	 * }
	 */

	@Test
	public void testAPrioriProbabilitiesProbNetXY() throws Exception {

		VariableElimination elimination1 = new VariableElimination(probNetXY);
		double probPositiveY;
		double probNegativeY;

		// A priori probabilities
		try {
			HashMap<Variable, TablePotential> aPrioriProbabilities;
			aPrioriProbabilities = elimination1.getProbsAndUtilities();
			// Read the variables
			Variable variableX = probNetXY.getVariable("X");
			assertNotNull(variableX);
			Variable variableY = probNetXY.getVariable("Y");
			assertNotNull(variableY);

			// test potential probabilities
			TablePotential X = (TablePotential) aPrioriProbabilities
					.get(variableX);
			assertEquals(prevalence, X.values[0], maxError);
			assertEquals(1.0 - prevalence, X.values[1], maxError);
			TablePotential Y = (TablePotential) aPrioriProbabilities
					.get(variableY);
			probPositiveY = prevalence * sensitivity + (1.0 - prevalence)
					* (1.0 - specificity);
			assertEquals(probPositiveY, Y.values[0], maxError);
			probNegativeY = prevalence * (1.0 - sensitivity)
					+ (1.0 - prevalence) * specificity;
			assertEquals(probNegativeY, Y.values[1], maxError);
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("testIndividualProbabilitiesEvidenceCase: a priori "
					+ "a simple Bayesian network with nodes X and Y, and the link X -> Y");
		}
	}

	@Test
	public void testAPosterioriProbabilitiesProbNetABC() throws Exception {
		// load a simple bayes net
		ProbNet peque;
		peque = probNetABC;

		VariableElimination elimination = new VariableElimination(peque);
		Variable variableA = peque.getVariable("A");
		assertNotNull(variableA);
		Variable variableB = peque.getVariable("B");
		assertNotNull(variableB);
		Variable variableC = peque.getVariable("C");
		assertNotNull(variableC);

		// A = absent
		EvidenceCase evidence1 = new EvidenceCase();
		evidence1.addFinding(peque, "A", "absent");
		HashMap<Variable, TablePotential> aAbsentProbabilities;
		elimination.setPostResolutionEvidence(evidence1);
		try {
			aAbsentProbabilities = elimination.getProbsAndUtilities();
			TablePotential A = (TablePotential) aAbsentProbabilities
					.get(variableA);
			assertEquals(0.0, A.values[0], maxError);
			assertEquals(1.0, A.values[1], maxError);
			TablePotential B = (TablePotential) aAbsentProbabilities
					.get(variableB);
			assertEquals(0.3, B.values[0], maxError);
			assertEquals(0.7, B.values[1], maxError);
			TablePotential C = (TablePotential) aAbsentProbabilities
					.get(variableC);
			assertEquals(0.808, C.values[0], maxError);
			assertEquals(0.192, C.values[1], maxError);
		} catch (Exception e) {
			fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
					+ " probabilities with peque.elv.\nException: "
					+ e.getMessage());
		}

		// A = present
		EvidenceCase evidence2 = new EvidenceCase();
		evidence2.addFinding(peque, "A", "present");
		HashMap<Variable, TablePotential> aPresentProbabilities;
		VariableElimination elimination3 = new VariableElimination(peque);
		elimination3.setPostResolutionEvidence(evidence2);
		try {
			aPresentProbabilities = elimination3.getProbsAndUtilities();
			TablePotential A = (TablePotential) aPresentProbabilities
					.get(variableA);
			assertEquals(1.0, A.values[0], maxError);
			assertEquals(0.0, A.values[1], maxError);
			TablePotential B = (TablePotential) aPresentProbabilities
					.get(variableB);
			assertEquals(0.1, B.values[0], maxError);
			assertEquals(0.9, B.values[1], maxError);
			TablePotential C = (TablePotential) aPresentProbabilities
					.get(variableC);
			assertEquals(0.146, C.values[0], maxError);
			assertEquals(0.854, C.values[1], maxError);
		} catch (Exception e) {
			fail("testIndividualProbabilitiesEvidenceCase: variable A = present"
					+ ". probabilities with peque.elv");
		}
	}
		
		
		@Test
		public void testPreAndPostResolutionAPosterioriProbabilitiesProbNetABC() throws Exception {
			// load a simple bayes net
			ProbNet peque;
			peque = probNetABC;

			VariableElimination elimination = new VariableElimination(peque);
			Variable variableA = peque.getVariable("A");
			assertNotNull(variableA);
			Variable variableB = peque.getVariable("B");
			assertNotNull(variableB);
			Variable variableC = peque.getVariable("C");
			assertNotNull(variableC);

			// A = absent
			EvidenceCase evidence1 = new EvidenceCase();
			evidence1.addFinding(peque, "A", "absent");
			HashMap<Variable, TablePotential> aAbsentProbabilities;
			elimination.setPreResolutionEvidence(evidence1);
			try {
				aAbsentProbabilities = elimination.getProbsAndUtilities();
				TablePotential A = (TablePotential) aAbsentProbabilities
						.get(variableA);
				assertEquals(0.0, A.values[0], maxError);
				assertEquals(1.0, A.values[1], maxError);
				TablePotential B = (TablePotential) aAbsentProbabilities
						.get(variableB);
				assertEquals(0.3, B.values[0], maxError);
				assertEquals(0.7, B.values[1], maxError);
				TablePotential C = (TablePotential) aAbsentProbabilities
						.get(variableC);
				assertEquals(0.808, C.values[0], maxError);
				assertEquals(0.192, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
						+ " probabilities with peque.elv.\nException: "
						+ e.getMessage());
			}

			EvidenceCase postEvidence = new EvidenceCase();
			postEvidence.addFinding(peque, "B", "present");
			elimination.setPostResolutionEvidence(postEvidence);
			try {
				aAbsentProbabilities = elimination.getProbsAndUtilities();
				TablePotential A = (TablePotential) aAbsentProbabilities
						.get(variableA);
				assertEquals(0.0, A.values[0], maxError);
				assertEquals(1.0, A.values[1], maxError);
				TablePotential B = (TablePotential) aAbsentProbabilities
						.get(variableB);
				assertEquals(1.0, B.values[0], maxError);
				assertEquals(0.0, B.values[1], maxError);
				TablePotential C = (TablePotential) aAbsentProbabilities
						.get(variableC);
				assertEquals(0.71, C.values[0], maxError);
				assertEquals(0.29, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
						+ " probabilities with peque.elv.\nException: "
						+ e.getMessage());
			}
			
			ArrayList<Variable> variablesOfInterest = new ArrayList<Variable>();
			variablesOfInterest = new ArrayList<Variable>();
			variablesOfInterest.add(variableC);
			try {
				aAbsentProbabilities = elimination.getProbsAndUtilities(variablesOfInterest);
				TablePotential C = (TablePotential) aAbsentProbabilities
						.get(variableC);
				assertEquals(0.71, C.values[0], maxError);
				assertEquals(0.29, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
						+ " probabilities with peque.elv.\nException: "
						+ e.getMessage());
			}
			
			
			
			
			// A = present
		/*	EvidenceCase evidence2 = new EvidenceCase();
			evidence2.addFinding(peque, "A", "present");
			HashMap<Variable, TablePotential> aPresentProbabilities;
			VariableElimination elimination3 = new VariableElimination(peque);
			elimination3.setPreResolutionEvidence(evidence2);
			try {
				aPresentProbabilities = elimination3.getProbsAndUtilities();
				TablePotential A = (TablePotential) aPresentProbabilities
						.get(variableA);
				assertEquals(1.0, A.values[0], maxError);
				assertEquals(0.0, A.values[1], maxError);
				TablePotential B = (TablePotential) aPresentProbabilities
						.get(variableB);
				assertEquals(0.1, B.values[0], maxError);
				assertEquals(0.9, B.values[1], maxError);
				TablePotential C = (TablePotential) aPresentProbabilities
						.get(variableC);
				assertEquals(0.146, C.values[0], maxError);
				assertEquals(0.854, C.values[1], maxError);
			} catch (Exception e) {
				fail("testIndividualProbabilitiesEvidenceCase: variable A = present"
						+ ". probabilities with peque.elv");
			}*/

		// A = present
		// Test when only we are interested in a subset of marginals
		/*
		 * EvidenceCase evidence3 = new EvidenceCase();
		 * evidence3.addFinding(peque, "A", "present"); HashMap<Variable,
		 * TablePotential> aPresentProbabilitiesSubset; VariableElimination
		 * elimination4 = new VariableElimination(peque);
		 * elimination4.setPostResolutionEvidence(evidence3.getFindings());
		 * ArrayList<Variable> interestVariables; interestVariables = new
		 * ArrayList<Variable>(2); interestVariables.add(variableA);
		 * interestVariables.add(variableC); try { aPresentProbabilitiesSubset =
		 * elimination4.getProbsAndUtilities(interestVariables); TablePotential
		 * A = (TablePotential)aPresentProbabilitiesSubset.get(variableA);
		 * assertEquals(0.0, A.values[0], maxError); assertEquals(1.0,
		 * A.values[1], maxError); TablePotential C =
		 * (TablePotential)aPresentProbabilitiesSubset.get(variableC);
		 * assertEquals(0.854, C.values[0], maxError); assertEquals(0.146,
		 * C.values[1], maxError); } catch (Exception e) {
		 * fail("testIndividualProbabilitiesEvidenceCase: variable A = present"
		 * + ". probabilities with peque.elv"); }
		 */
	}

	@Test
	public void testAPosterioriProbabilitiesProbNetXYZ() throws Exception {
		ProbNet peque;

		peque = probNetXYZ;

		VariableElimination elimination = new VariableElimination(peque);
		Variable variableX = peque.getVariable("X");
		assertNotNull(variableX);
		Variable variableY = peque.getVariable("Y");
		assertNotNull(variableY);
		Variable variableZ = peque.getVariable("Z");
		assertNotNull(variableZ);

		// A = absent
		EvidenceCase evidence1 = new EvidenceCase();
		evidence1.addFinding(peque, "Y", "positive");
		HashMap<Variable, TablePotential> yPositiveProbabilities;
		elimination.setPostResolutionEvidence(evidence1);
		try {
			yPositiveProbabilities = elimination.getProbsAndUtilities();
			TablePotential X = (TablePotential) yPositiveProbabilities
					.get(variableX);
			checkProbabilities(X, 0.9796034);
			TablePotential Y = (TablePotential) yPositiveProbabilities
					.get(variableY);
			checkProbabilities(Y, 1.0);
			TablePotential Z = (TablePotential) yPositiveProbabilities
					.get(variableZ);
			checkProbabilities(Z, 0.86);
		} catch (Exception e) {
			fail("testIndividualProbabilitiesEvidenceCase: variable Y = positive."
					+ " probabilities with xyz.pgmx.\nException: "
					+ e.getMessage());
		}

	}

	private void checkProbabilities(TablePotential pot, double... values) {

		double[] potValues = pot.values;
		int potValuesLength = potValues.length;
		assertEquals(values.length + 1, potValuesLength);
		double sum;
		sum = 0.0;
		for (int i = 0; i < potValuesLength - 1; i++) {
			double expected = values[i];
			assertEquals(potValues[i], expected, maxError);
			sum = sum + expected;
		}
		assertEquals(1.0 - sum, potValues[potValuesLength - 1], maxError);
	}

	private void checkUtility(TablePotential x, double v) {

		assertEquals(1, x.getTableSize());
		assertEquals(x.values[0], v, maxError);

	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testEvaluationIDDiagnosisProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet diagram;

		diagram = iDDiagnosisProblem;

		VariableElimination variableElimination = new VariableElimination(
				diagram);
		try {
			// test max expected utility
			Double meuEvaluation = variableElimination.getGlobalUtility().values[0];
			assertEquals(96.006, meuEvaluation, maxError);

			// Test optimal policy
			Variable D = diagram.getVariable("D");
			HashMap<Variable, TablePotential> optimalStrategy = variableElimination
					.getOptimizedPolicies();
			TablePotential policy = optimalStrategy.get(D);
			assertNotNull(policy);

			// Test the size of the domain of the policy
			ArrayList<Variable> domainPolicy = policy.getVariables();
			domainPolicy.remove(D);
			assertEquals(1, domainPolicy.size());

			// Test the expected utilities of the policy
			// StrategyUtilities strategyUtilities =
			// variableElimination.getUtilityTables();
			// TablePotential policyUtilities =
			// strategyUtilities.getUtilities(D);

			// Test the optimal choice of the policy
			double[] truePolicy = { 1.0, 0.0, 0.0, 1.0 };

			assertTrue(areEquals(policy.getValues(), truePolicy));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}
	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testAPrioriProbabilitiesIDDiagnosisProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet diagram;

		diagram = iDDiagnosisProblem;

		VariableElimination elimination1 = new VariableElimination(diagram);
		Variable variableX = diagram.getVariable("X");
		assertNotNull(variableX);
		Variable variableY = diagram.getVariable("Y");
		assertNotNull(variableY);
		Variable variableD = diagram.getVariable("D");
		assertNotNull(variableD);

		// A priori probabilities
		try {
			HashMap<Variable, TablePotential> aPrioriProbabilities;
			aPrioriProbabilities = elimination1.getProbsAndUtilities();
			// test potential probabilities
			TablePotential X = (TablePotential) aPrioriProbabilities
					.get(variableX);
			double[] valuesX = X.values;
			assertEquals(0.07, valuesX[0], maxError);
			assertEquals(0.93, valuesX[1], maxError);
			TablePotential Y = (TablePotential) aPrioriProbabilities
					.get(variableY);
			double[] valuesY = Y.values;
			assertEquals(0.0916, valuesY[0], maxError);
			assertEquals(0.9084, valuesY[1], maxError);
			TablePotential D = (TablePotential) aPrioriProbabilities
					.get(variableD);
			double[] valuesD = D.values;
			assertEquals(0.0916, valuesD[0], maxError);
			assertEquals(0.9084, valuesD[1], maxError);
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("testIndividualProbabilitiesEvidenceCase: a priori "
					+ "probabilities with probNetABC");
		}
	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	public void testEvaluationIDDecisionTestProblem(ProbNet diagram)
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		Variable variableX = null;
		Variable variableY = null;
		Variable variableT = null;
		Variable variableD = null;
		Variable variableU1 = null;
		Variable variableU2 = null;

		VariableElimination variableElimination = new VariableElimination(
				diagram);
		try {
			// test max expected utility
			Double meuEvaluation = variableElimination.getGlobalUtility().values[0];
			assertEquals(96.006, meuEvaluation, maxError);

			// Test optimal policy
			variableT = diagram.getVariable("T");
			variableD = diagram.getVariable("D");
			HashMap<Variable, TablePotential> optimalStrategy = variableElimination
					.getOptimizedPolicies();
			TablePotential policyT = optimalStrategy.get(variableT);
			TablePotential policyD = optimalStrategy.get(variableD);
			assertNotNull(policyT);
			assertNotNull(policyD);

			// Test the size of the domain of the policy of T
			assertTrue(checkPolicy(policyT, variableT, 0));

			// Test the size of the domain of the policy of D
			assertTrue(checkPolicy(policyD, variableD, 2));

			// Test the a priori case
			HashMap<Variable, TablePotential> aPrioriProbabilities = variableElimination
					.getProbsAndUtilities();
			// Read the variables
			variableX = diagram.getVariable("X");
			assertNotNull(variableX);
			variableY = diagram.getVariable("Y");
			assertNotNull(variableY);
			variableU1 = diagram.getVariable("U1");
			assertNotNull(variableU1);
			variableU2 = diagram.getVariable("U2");
			assertNotNull(variableU2);

			checkProbabilityPotential(aPrioriProbabilities, variableX, 0.07);
			checkProbabilityPotential(aPrioriProbabilities, variableY, 0.0916,
					0.9084);
			checkProbabilityPotential(aPrioriProbabilities, variableD, 0.0916);
			checkProbabilityPotential(aPrioriProbabilities, variableT, 1.0);
			checkUtilityPotential(aPrioriProbabilities, variableU1, 98.006);
			checkUtilityPotential(aPrioriProbabilities, variableU2, -2.0);

			// Test the expected utilities of the policy
			// StrategyUtilities strategyUtilities =
			// variableElimination.getUtilityTables();
			// TablePotential policyUtilities =
			// strategyUtilities.getUtilities(D);

			// Test the optimal choice of the policy
			// double[] truePolicy = {1.0, 0.0, 0.0, 1.0};

			// assertTrue(areEquals(policy.getValues(),truePolicy));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}

		/*
		 * EvidenceCase evi;
		 * 
		 * evi = new EvidenceCase(); boolean incompatibleEvidence = false; try {
		 * evi.addFinding(diagram,"T","no");
		 * variableElimination.setPostResolutionEvidence(evi.getFindings());
		 * 
		 * HashMap<Variable, TablePotential> aPosterioriProbabilities;
		 * 
		 * aPosterioriProbabilities =
		 * variableElimination.getProbsAndUtilities(); } catch
		 * (InvalidStateException e) { e.printStackTrace(); } catch
		 * (IncompatibleEvidenceException e) { incompatibleEvidence = true; }
		 * assertTrue(incompatibleEvidence);
		 */

	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testEvaluationIDDecisionTestProblemWithoutSV()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {

		testEvaluationIDDecisionTestProblem(iDDecisionTestProblemWithoutSV);

	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testEvaluationIDDecisionTestProblemWithSV()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {

		testEvaluationIDDecisionTestProblem(iDDecisionTestProblemWithSV);

	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testPosteriorProbsAndUtilsIDDecisionTestProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet diagram;


		diagram = iDDecisionTestProblemWithoutSV;

		VariableElimination variableElimination = new VariableElimination(
				diagram);

		/*
		 * EvidenceCase evi;
		 * 
		 * evi = new EvidenceCase(); boolean incompatibleEvidence = false; try {
		 * evi.addFinding(diagram,"T","no");
		 * variableElimination.setPostResolutionEvidence(evi.getFindings());
		 * 
		 * HashMap<Variable, TablePotential> aPosterioriProbabilities;
		 * 
		 * aPosterioriProbabilities =
		 * variableElimination.getProbsAndUtilities(); } catch
		 * (InvalidStateException e) { e.printStackTrace(); } catch
		 * (IncompatibleEvidenceException e) { incompatibleEvidence = true; }
		 * assertTrue(incompatibleEvidence);
		 */

		checkPosteriorProbsAndUtilitiesDecisionTestProblem(variableElimination,
				diagram, "D", "no", 1.0, 0.0, 1.0, 0.0, 0.0069352708058,
				99.51453104359314, -2.0);
		checkPosteriorProbsAndUtilitiesDecisionTestProblem(variableElimination,
				diagram, "Y", "negative", 1.0, 0.0, 1.0, 0.0, 0.0069352708058,
				99.51453104359314, -2.0);
		checkPosteriorProbsAndUtilitiesDecisionTestProblem(variableElimination,
				diagram, "T", "yes", 1.0, 0.0916, 0.9084, 0.0916, 0.07, 98.006,
				-2.0);

		EvidenceCase evi = new EvidenceCase();
		try {
			evi.addFinding(diagram, "T", "yes");
			evi.addFinding(diagram, "Y", "positive");
		} catch (InvalidStateException e) {
			e.printStackTrace();
		} catch (IncompatibleEvidenceException e) {
			e.printStackTrace();
		}

		checkPosteriorProbsAndUtilitiesEvidenceDecisionTestProblem(
				variableElimination, diagram, evi, 1.0, 1.0, 0.0, 1.0,
				0.6954148, 83.045851, -2.0);
		try {
			evi.addFinding(diagram, "X", "present");

		} catch (InvalidStateException e) {
			e.printStackTrace();
		} catch (IncompatibleEvidenceException e) {
			e.printStackTrace();
		}

		// checkPosteriorProbsAndUtilitiesEvidenceDecisionTestProblem(variableElimination,diagram,evi,1.0,1.0,0.0,1.0,1.0,80.0,-2.0);

	}

	private void checkPosteriorProbsAndUtilitiesDecisionTestProblem(
			VariableElimination variableElimination, ProbNet diagram,
			String nameVariable, String state, double t, double y1, double y2,
			double d, double x, double u1, double u2) {
		EvidenceCase evi;
		evi = new EvidenceCase();
		try {
			evi.addFinding(diagram, nameVariable, state);
		} catch (ProbNodeNotFoundException e) {
			e.printStackTrace();
		} catch (InvalidStateException e) {
			e.printStackTrace();
		} catch (IncompatibleEvidenceException e) {
			e.printStackTrace();
		}
		checkPosteriorProbsAndUtilitiesEvidenceDecisionTestProblem(
				variableElimination, diagram, evi, t, y1, y2, d, x, u1, u2);

	}

	private void checkPosteriorProbsAndUtilitiesEvidenceDecisionTestProblem(
			VariableElimination variableElimination, ProbNet diagram,
			EvidenceCase evi, double t, double y1, double y2, double d,
			double x, double u1, double u2) {

		Variable variableX = null;
		Variable variableY = null;
		Variable variableT = null;
		Variable variableD = null;
		Variable variableU1 = null;
		Variable variableU2 = null;

		try {
			variableT = diagram.getVariable("T");
			variableD = diagram.getVariable("D");

			variableX = diagram.getVariable("X");

			variableY = diagram.getVariable("Y");

			variableU1 = diagram.getVariable("U1");

			variableU2 = diagram.getVariable("U2");
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}

		try {
			variableElimination.setPostResolutionEvidence(evi);
			HashMap<Variable, TablePotential> aPosterioriProbabilities = null;
			try {
				aPosterioriProbabilities = variableElimination
						.getProbsAndUtilities();
			} catch (NotEnoughMemoryException e) {
				//
				e.printStackTrace();
			}
			checkProbabilityPotential(aPosterioriProbabilities, variableX, x);
			checkProbabilityPotential(aPosterioriProbabilities, variableY, y1,
					y2);
			checkProbabilityPotential(aPosterioriProbabilities, variableD, d);
			checkProbabilityPotential(aPosterioriProbabilities, variableT, t);
			checkUtilityPotential(aPosterioriProbabilities, variableU1, u1);
			checkUtilityPotential(aPosterioriProbabilities, variableU2, u2);
		} catch (IncompatibleEvidenceException e) {
			//
			e.printStackTrace();
		}

	}

	private void checkUtilityPotential(
			HashMap<Variable, TablePotential> aPrioriProbabilities,
			Variable variableU, double u) {
		TablePotential U = (TablePotential) aPrioriProbabilities.get(variableU);
		checkUtility(U, u);

	}

	private void checkProbabilityPotential(
			HashMap<Variable, TablePotential> aPrioriProbabilities,
			Variable variableX, double... x) {
		TablePotential X = (TablePotential) aPrioriProbabilities.get(variableX);
		checkProbabilities(X, x);

	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testEvaluationIDDecisionTestProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet diagram;

		diagram = iDDecisionTestProblemWithSV;

		VariableElimination variableElimination = new VariableElimination(
				diagram);
		try {
			// test max expected utility
			Double meuEvaluation = variableElimination.getGlobalUtility().values[0];
			assertEquals(96.006, meuEvaluation, maxError);

			// Test optimal policy
			Variable T = diagram.getVariable("T");
			Variable D = diagram.getVariable("D");
			HashMap<Variable, TablePotential> optimalStrategy = variableElimination
					.getOptimizedPolicies();
			TablePotential policyT = optimalStrategy.get(T);
			TablePotential policyD = optimalStrategy.get(D);
			assertNotNull(policyT);
			assertNotNull(policyD);

			// Test the size of the domain of the policy of T
			assertTrue(checkPolicy(policyT, T, 0));

			// Test the size of the domain of the policy of D
			assertTrue(checkPolicy(policyD, D, 2));

			// Test the expected utilities of the policy
			// StrategyUtilities strategyUtilities =
			// variableElimination.getUtilityTables();
			// TablePotential policyUtilities =
			// strategyUtilities.getUtilities(D);

			// Test the optimal choice of the policy
			// double[] truePolicy = {1.0, 0.0, 0.0, 1.0};

			// assertTrue(areEquals(policy.getValues(),truePolicy));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}
	}

	private boolean checkPolicy(TablePotential policy, Variable d, int numVar) {
		ArrayList<Variable> domainPolicy = policy.getVariables();
		domainPolicy.remove(d);
		return (numVar == domainPolicy.size());
	}

	/**
	 * Test for diagnosis problem
	 * 
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws NotEnoughMemoryException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testEvaluationIDUniformDiagnosisProblem()
			throws NotEnoughMemoryException, FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet diagram;

		diagram = iDUniformDiagnosisProblem;

		VariableElimination variableElimination = new VariableElimination(
				diagram);
		try {
			// test max expected utility
			Double meuEvaluation = variableElimination.getGlobalUtility().values[0];
			assertEquals(10.0, meuEvaluation, maxError);

			// Test optimal policy
			Variable D = diagram.getVariable("D");
			HashMap<Variable, TablePotential> optimalStrategy = variableElimination
					.getOptimizedPolicies();
			TablePotential policy = optimalStrategy.get(D);
			assertNotNull(policy);

			// Test the size of the domain of the policy
			ArrayList<Variable> domainPolicy = policy.getVariables();
			domainPolicy.remove(D);
			assertEquals(1, domainPolicy.size());

			// Test the expected utilities of the policy
			// StrategyUtilities strategyUtilities =
			// variableElimination.getUtilityTables();
			// TablePotential policyUtilities =
			// strategyUtilities.getUtilities(D);

			// Test the optimal choice of the policy
			// double[] truePolicy = {1.0, 0.0, 0.0, 1.0};
			double[] truePolicy = { 0.5, 0.5, 0.5, 0.5 };

			assertTrue(areEquals(policy.getValues(), truePolicy));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}
	}
	
	@Test
	public void testPreAndPostResolutionEvidenceIDDecisionTestProblem() throws NotEvaluableNetworkException{
		ProbNet diagram = iDDecisionTestProblemWithSV;

		VariableElimination variableElimination = new VariableElimination(
				diagram);
		
		
		
		try {
			Variable variableT = diagram.getVariable("T");
			Variable variableD = diagram.getVariable("D");
			
			EvidenceCase preResolutionEvidence = new EvidenceCase();
			preResolutionEvidence.addFinding(diagram,"X","present");
			variableElimination.setPreResolutionEvidence(preResolutionEvidence);
			// test max expected utility
			Double meuEvaluation = variableElimination.getGlobalUtility().values[0];
			assertEquals(80.0, meuEvaluation, maxError);

			// Test optimal policy
			
		/*	HashMap<Variable, TablePotential> optimalStrategy = variableElimination
					.getOptimizedPolicies();
			TablePotential policyT = optimalStrategy.get(variableT);
			TablePotential policyD = optimalStrategy.get(variableD);
			assertNotNull(policyT);
			assertNotNull(policyD);

			// Test the size of the domain of the policy of T
			assertTrue(checkPolicy(policyT, variableT, 0));

			// Test the size of the domain of the policy of D
			assertTrue(checkPolicy(policyD, variableD, 2));

			// Test the a priori case
			HashMap<Variable, TablePotential> aPrioriProbabilities = variableElimination
					.getProbsAndUtilities();*/
			// Read the variables
		/*	variableX = diagram.getVariable("X");
			assertNotNull(variableX);
			variableY = diagram.getVariable("Y");
			assertNotNull(variableY);
			variableU1 = diagram.getVariable("U1");
			assertNotNull(variableU1);
			variableU2 = diagram.getVariable("U2");
			assertNotNull(variableU2);

			checkProbabilityPotential(aPrioriProbabilities, variableX, 0.07);
			checkProbabilityPotential(aPrioriProbabilities, variableY, 0.0916,
					0.9084);
			checkProbabilityPotential(aPrioriProbabilities, variableD, 0.0916);
			checkProbabilityPotential(aPrioriProbabilities, variableT, 1.0);
			checkUtilityPotential(aPrioriProbabilities, variableU1, 98.006);
			checkUtilityPotential(aPrioriProbabilities, variableU2, -2.0);*/

			// Test the expected utilities of the policy
			// StrategyUtilities strategyUtilities =
			// variableElimination.getUtilityTables();
			// TablePotential policyUtilities =
			// strategyUtilities.getUtilities(D);

			// Test the optimal choice of the policy
			// double[] truePolicy = {1.0, 0.0, 0.0, 1.0};

			// assertTrue(areEquals(policy.getValues(),truePolicy));
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("Exception in testTrivial1");
		}
	}

	private boolean areEquals(double[] v1, double[] v2) {
		boolean areEquals = true;
		int v1length;
		int i;

		v1length = v1.length;

		areEquals = (v1length == v2.length);
		i = 0;
		while (areEquals && i < v1length) {
			areEquals = Math.abs(v1[i] - v2[i]) < maxError;
			i = i + 1;
		}
		return areEquals;

	}

}
