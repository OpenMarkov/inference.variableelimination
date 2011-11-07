package org.openmarkov.inference.variableElimination;

/** @author marias */
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

import java.util.ArrayList;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;

public class VarEliminationBNTest {

	private final double maxError = 1E-6;
	
	@Before
	public void setUp() throws Exception {
	}

	@Test
	/** Performs these tests:
	 * <ol>
	 * <li>Bayesian network peque.elv. 3 nodes: A, B, C. Links: A->B, A->C, B->C
	 * <ol><li>A priori probabilities
	 * <li>A = false
	 * </ol>
	 * </ol> */
	public void testIndividualProbabilitiesEvidenceCase1() throws Exception {
		// load a simple bayes net
		ProbNet peque;
		String fileName = IOTests.testsPath + "peque.elv";
		peque = ElviraParser.getUniqueInstance().loadProbNet(fileName);
		if (peque == null) {
			fail("Can not read probNet: " + fileName);
		}
		
		VarEliminationBN elimination1 = 
			new VarEliminationBN(peque, new PNESupport(peque, false));
		Variable variableA = peque.getVariable("A");
		assertNotNull(variableA);
		Variable variableB = peque.getVariable("B");
		assertNotNull(variableB);
		Variable variableC = peque.getVariable("C");
		assertNotNull(variableC);
		
		// A priori probabilities
		try {
			HashMap<Variable, Potential> aPrioriProbabilities;
			aPrioriProbabilities = elimination1.individualProbabilities(
					new EvidenceCase());
			// test potential probabilities
			TablePotential A = 
				(TablePotential)aPrioriProbabilities.get(variableA);
			assertEquals(0.2, A.values[0], maxError);
			assertEquals(0.8, A.values[1], maxError);
			TablePotential B = 
				(TablePotential)aPrioriProbabilities.get(variableB);
			assertEquals(0.86, B.values[0], maxError);
			assertEquals(0.14, B.values[1], maxError);
			TablePotential C = 
				(TablePotential)aPrioriProbabilities.get(variableC);
			assertEquals(0.7216, C.values[0], maxError);
			assertEquals(0.2784, C.values[1], maxError);
		} catch (Exception e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
			fail("testIndividualProbabilitiesEvidenceCase: a priori " 
					+ "probabilities with peque.elv");
		}
		
		// A = absent
		EvidenceCase evidence1 = new EvidenceCase();
		evidence1.addFinding(peque, "A", "ausente");
		HashMap<Variable, Potential> aAbsentProbabilities;
		VarEliminationBN elimination2 = new VarEliminationBN(peque, null);
		try {
			aAbsentProbabilities = 
				elimination2.individualProbabilities(evidence1);
			TablePotential B = 
				(TablePotential)aAbsentProbabilities.get(variableB);
			assertEquals(0.7, B.values[0], maxError);
			assertEquals(0.3, B.values[1], maxError);
			TablePotential C = 
				(TablePotential)aAbsentProbabilities.get(variableC);
			assertEquals(0.192, C.values[0], maxError);
			assertEquals(0.808, C.values[1], maxError);
		} catch (Exception e) {
			fail("testIndividualProbabilitiesEvidenceCase: variable A = absent."
					+ " probabilities with peque.elv.\nException: " + 
					e.getMessage() + "\n" + e.getStackTrace());
		}

		// A = present
		EvidenceCase evidence2 = new EvidenceCase();
		evidence2.addFinding(peque, "A", "presente");
		HashMap<Variable, Potential> aPresentProbabilities;
		VarEliminationBN elimination3 = new VarEliminationBN(peque, null);
		try {
			aPresentProbabilities = 
				elimination3.individualProbabilities(evidence2);
			TablePotential B = 
				(TablePotential)aPresentProbabilities.get(variableB);
			assertEquals(0.9, B.values[0], maxError);
			assertEquals(0.1, B.values[1], maxError);
			TablePotential C = 
				(TablePotential)aPresentProbabilities.get(variableC);
			assertEquals(0.854, C.values[0], maxError);
			assertEquals(0.146, C.values[1], maxError);
		} catch (Exception e) {
			fail("testIndividualProbabilitiesEvidenceCase: variable A = present"
					+ ". probabilities with peque.elv");
		}
	}

	@Test
	public void testIndividualProbabilitiesEvidenceCase2() throws Exception {
		// load a medium size bayes net
		String fileName = IOTests.testsPath + "PruebaInferencia.elv";
		ProbNet prueba2 = 
			ElviraParser.getUniqueInstance().loadProbNet(fileName);
		if (prueba2 == null) {
			fail("Can not read probNet: " + fileName);
		}
		
		VarEliminationBN elimination = 
			new VarEliminationBN(prueba2, new PNESupport(prueba2, false));

		ArrayList<Variable> queryVariables = new ArrayList<Variable>();
		EvidenceCase evidence = new EvidenceCase();
		Variable variableA = prueba2.getVariable("A");
		Variable variableD = prueba2.getVariable("D");
		Variable variableE = prueba2.getVariable("E");
		Variable variableF = prueba2.getVariable("F");
		Variable variableI = prueba2.getVariable("I");
		Finding aFinding = new Finding(variableA, 1);
		Finding dFinding = new Finding(variableD, 1);
		evidence.addFinding(aFinding);
		evidence.addFinding(dFinding);
		queryVariables.add(variableE);
		queryVariables.add(variableF);
		queryVariables.add(variableI);
		try {
			HashMap<Variable, Potential> evidenceProbabilities = 
				elimination.individualProbabilities(queryVariables, evidence);
			TablePotential ePotential = 
				(TablePotential)evidenceProbabilities.get(variableE);
			assertEquals(0.74935933, ePotential.values[1], maxError);
			TablePotential fPotential = 
				(TablePotential)evidenceProbabilities.get(variableF);
			assertEquals(0.3929164, fPotential.values[1], maxError);
			TablePotential iPotential = 
				(TablePotential)evidenceProbabilities.get(variableI);
			assertEquals(0.0966667, iPotential.values[1], maxError);
		} catch (Exception e) {
			System.err.println(e.getMessage());
			System.err.println(e.getStackTrace());
		}
	}
	
	@Test
	public void testIndividualProbabilitiesEvidenceCase3() throws Exception {
		// load a complex bayes net
		String fileName = IOTests.testsPath + "alarm.elv";
		ProbNet alarm = ElviraParser.getUniqueInstance().loadProbNet(fileName);
		assertNotNull(alarm);
		ProbNet alarm2 = alarm.copy();
		VarEliminationBN elimination1 = 
			new VarEliminationBN(alarm, new PNESupport(alarm2, false));

		// Test a priori probabilities
			HashMap<Variable, Potential> aPrioriProbabilities;
			aPrioriProbabilities = 
				elimination1.individualProbabilities(new EvidenceCase());
			// test potential probabilities
			Variable HISTORY = alarm.getVariable("HISTORY");
			Variable VENTTUBE = alarm.getVariable("VENTTUBE");
			Variable VENTLUNG = alarm.getVariable("VENTLUNG");
			Variable CATECHOL = alarm.getVariable("CATECHOL");
			TablePotential history = 
				(TablePotential)aPrioriProbabilities.get(HISTORY);
			assertEquals(0.9455, history.values[0], maxError);
			assertEquals(0.0545, history.values[1], maxError);
			TablePotential venttube = 
				(TablePotential)aPrioriProbabilities.get(VENTTUBE);
			assertEquals(0.0583840, venttube.values[0], maxError);
			assertEquals(0.0153760, venttube.values[1], maxError);
			assertEquals(0.7340320, venttube.values[2], maxError);
			assertEquals(0.1922080, venttube.values[3], maxError);
			TablePotential ventlung = 
				(TablePotential)aPrioriProbabilities.get(VENTLUNG);
			assertEquals(0.0257272, ventlung.values[0], maxError);
			assertEquals(0.0116437, ventlung.values[1], maxError);
			assertEquals(0.2199898, ventlung.values[2], maxError);
			assertEquals(0.7426393, ventlung.values[3], maxError);
			TablePotential catechol = 
				(TablePotential)aPrioriProbabilities.get(CATECHOL);
			assertEquals(0.8998657, catechol.values[0], maxError);
			assertEquals(0.1001343, catechol.values[1], maxError);

		// MINVOLSET = normal
		EvidenceCase evidence = new EvidenceCase();
		Variable minvolset = alarm2.getVariable("MINVOLSET");
		Finding minivoltsetFinding = new Finding(minvolset, 1);
		evidence.addFinding(minivoltsetFinding);
		// HR = high
		Variable hr = alarm2.getVariable("HR");
		Finding hrFinding = new Finding(hr, 0);
		evidence.addFinding(hrFinding);
		
		HISTORY = alarm2.getVariable("HISTORY");
		VENTTUBE = alarm2.getVariable("VENTTUBE");
		Variable VENTMACH = alarm2.getVariable("VENTMACH");
		VENTLUNG = alarm2.getVariable("VENTLUNG");
		CATECHOL = alarm2.getVariable("CATECHOL");
		
		ArrayList<Variable> queryVariables = new ArrayList<Variable>();
		queryVariables.add(HISTORY);
		queryVariables.add(VENTTUBE);
		queryVariables.add(VENTMACH);
		queryVariables.add(VENTLUNG);
		queryVariables.add(HISTORY);
		queryVariables.add(CATECHOL);

		VarEliminationBN elimination2 = new VarEliminationBN(alarm2, null);

		// test potential probabilities
		HashMap<Variable, Potential> evidenceProbabilities = 
				elimination2.individualProbabilities(queryVariables, evidence);
		TablePotential ventmatch = 
				(TablePotential)evidenceProbabilities.get(VENTMACH);
		assertEquals(0.008315, ventmatch.values[0], maxError);
		assertEquals(0.93919798, ventmatch.values[1], maxError);
		assertEquals(0.00874784, ventmatch.values[2], maxError);
		assertEquals(0.04373919, ventmatch.values[3], maxError);
		history = (TablePotential)evidenceProbabilities.get(HISTORY);
		assertEquals(0.9455, history.values[0], maxError);
		assertEquals(0.0545, history.values[1], maxError);
		venttube = (TablePotential)evidenceProbabilities.get(VENTTUBE);
		assertEquals(0.01500815, venttube.values[0], maxError);
		assertEquals(0.01124751, venttube.values[1], maxError);
		assertEquals(0.83688959, venttube.values[2], maxError);
		assertEquals(0.13685476, venttube.values[3], maxError);
		ventlung = (TablePotential)evidenceProbabilities.get(VENTLUNG);
		assertEquals(0.02090688, ventlung.values[0], maxError);
		assertEquals(0.00907280, ventlung.values[1], maxError);
		assertEquals(0.14257276, ventlung.values[2], maxError);
		assertEquals(0.82744777, ventlung.values[3], maxError);
		catechol = (TablePotential)evidenceProbabilities.get(CATECHOL);
		assertEquals(0.99479282, catechol.values[0], maxError);
		assertEquals(0.00520718, catechol.values[1], maxError);
	}
	
}
