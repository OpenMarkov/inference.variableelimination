package org.openmarkov.inference.variableElimination.networks;

import java.util.Arrays;

import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;

public class Networks {

	public static ProbNet buildID_CEA_2therapies_java () {
		ProbNet probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
		// Criteria
		probNet.getInferenceOptions().getMultiCriteriaOptions().setMulticriteriaType(MulticriteriaOptions.Type.COST_EFFECTIVENESS);

		Criterion costCriterion = new Criterion("cost");
		costCriterion.setCECriterion(Criterion.CECriterion.Cost);
		Criterion effectivenessCriterion = new Criterion("effectiveness");
		effectivenessCriterion.setCECriterion(Criterion.CECriterion.Effectiveness);

		// Variables
		Variable varDisease = new Variable("Disease", "absent", "present");
		Variable varTherapy = new Variable("Therapy", "no", "therapy 1", "therapy 2");

		Variable varCost_of_therapy = new Variable("Cost of therapy");
		varCost_of_therapy.setDecisionCriterion(costCriterion);

		Variable varEffectiveness = new Variable("Effectiveness");
		varEffectiveness.setDecisionCriterion(effectivenessCriterion);

		// Nodes
		Node nodeDisease= probNet.addNode(varDisease, NodeType.CHANCE);
		Node nodeTherapy= probNet.addNode(varTherapy, NodeType.DECISION);
		Node nodeCost_of_therapy= probNet.addNode(varCost_of_therapy, NodeType.UTILITY);
		Node nodeEffectiveness= probNet.addNode(varEffectiveness, NodeType.UTILITY);

		// Links
		probNet.makeLinksExplicit(false);
		probNet.addLink(nodeDisease, nodeEffectiveness, true);
		probNet.addLink(nodeTherapy, nodeCost_of_therapy, true);
		probNet.addLink(nodeTherapy, nodeEffectiveness, true);

		// Potentials
		TablePotential potDisease = new TablePotential(Arrays.asList(varDisease), PotentialRole.CONDITIONAL_PROBABILITY);
		potDisease.values = new double[]{0.86, 0.14};
		nodeDisease.setPotential(potDisease);

		TablePotential potCost_of_therapy = new TablePotential(varCost_of_therapy,Arrays.asList(varTherapy));
		potCost_of_therapy.values = new double[]{0, 20000, 70000};
		nodeCost_of_therapy.setPotential(potCost_of_therapy);

		TablePotential potEffectiveness = new TablePotential(varEffectiveness,Arrays.asList(varDisease, varTherapy));
		potEffectiveness.values = new double[]{10, 1.2, 9.9, 4, 9.3, 6.5};
		nodeEffectiveness.setPotential(potEffectiveness);

		// Link restrictions and revealing states
		// Always observed nodes

		return probNet;
	}

	public static ProbNet buildID_CEA_minimal_java () {
		ProbNet probNet = new ProbNet(InfluenceDiagramType.getUniqueInstance());
		// Criteria
		probNet.getInferenceOptions().getMultiCriteriaOptions().setMulticriteriaType(MulticriteriaOptions.Type.COST_EFFECTIVENESS);

		Criterion costCriterion = new Criterion("cost");
		costCriterion.setCECriterion(Criterion.CECriterion.Cost);
		Criterion effectivenessCriterion = new Criterion("effectiveness");
		effectivenessCriterion.setCECriterion(Criterion.CECriterion.Effectiveness);

		// Variables
		Variable varTherapy = new Variable("Therapy", "no", "yes");
		Variable varEffectiveness = new Variable("Effectiveness");
		varEffectiveness.setDecisionCriterion(effectivenessCriterion);

		Variable varCost = new Variable("Cost");
		varCost.setDecisionCriterion(costCriterion);

		// Nodes
		Node nodeTherapy= probNet.addNode(varTherapy, NodeType.DECISION);
		Node nodeEffectiveness= probNet.addNode(varEffectiveness, NodeType.UTILITY);
		Node nodeCost= probNet.addNode(varCost, NodeType.UTILITY);

		// Links
		probNet.makeLinksExplicit(false);
		probNet.addLink(nodeTherapy, nodeEffectiveness, true);
		probNet.addLink(nodeTherapy, nodeCost, true);

		// Potentials
		TablePotential potEffectiveness = new TablePotential(varEffectiveness,Arrays.asList(varTherapy));
		potEffectiveness.values = new double[]{0.8, 1.3};
		nodeEffectiveness.setPotential(potEffectiveness);

		TablePotential potCost = new TablePotential(varCost,Arrays.asList(varTherapy));
		potCost.values = new double[]{0, 14000};
		nodeCost.setPotential(potCost);

		// Link restrictions and revealing states
		// Always observed nodes

		return probNet;
	}
}