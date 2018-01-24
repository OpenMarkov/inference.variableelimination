package org.openmarkov.inference.variableElimination.tasks;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.BasicOperations;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.MulticriteriaOptions;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.inference.tasks.TaskUtilities;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.NoMixedParents;
import org.openmarkov.core.model.network.constraint.NoSuperValueNode;
import org.openmarkov.core.model.network.constraint.OnlyAtemporalVariables;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.DecisionAnalysisNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.MIDType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;

import java.util.ArrayList;
import java.util.List;

public abstract class VariableElimination extends InferenceAlgorithm {

	/**
	 * Elimination heuristic factory
	 **/
	protected HeuristicFactory heuristicFactory;

	/**
	 * Evidence when the network has been resolved.
	 * In influence diagrams this is Luque and Diez's evidence.
	 */
	private EvidenceCase postResolutionEvidence;

	/**
	 * Policies set by the user. The optimal policy would only be calculated for the decisions
	 * without imposed policies.
	 * Each policy is stochastic, which implies it is a probability potential whose domain
	 * contains the decision.
	 */
	private List<TablePotential> imposedPolicies;

	/**
	 * @param probNet The network used in the inference
	 * @throws NotEvaluableNetworkException
	 */
	public VariableElimination(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);

		setHeuristicFactory(new HeuristicFactory() {
			@Override public EliminationHeuristic getHeuristic(ProbNet probNet, List<List<Variable>> variables) {
				return new SimpleElimination(probNet, variables);
			}
		});
	}

	/**
	 * This operations transform a PGM into another PGM of the same type that can be evaluated by the algorithm
	 */
	protected void generalPreprocessing() throws NotEvaluableNetworkException {
		boolean isTemporal = !probNet.hasConstraint(OnlyAtemporalVariables.class);

		// 2. If the network has temporal nodes, expand the network to the specified horizon.
		if (isTemporal) {
			probNet = TaskUtilities.expandNetwork(probNet, isTemporal);
		}

		//TODO - 3. Convert the decision nodes with imposed policies into chance nodes
		probNet = TaskUtilities.addPoliciesImposedByUser(probNet);


		// 4. Extend the pre-resolution evidence (the post-resolution evidence is not taken into account). Some potentials may generate pre-resolution findings; for example, a delta potential or a table in which the probability of one of the values (states) of the variables is 1.
		probNet = TaskUtilities.extendPreResolutionEvidence(probNet, getPreResolutionEvidence());

		// 5. If the network has temporal nodes, apply discounts.
		probNet = TaskUtilities.applyDiscounts(probNet, isTemporal);

		// 6. Scale each utility according to the corresponding criterion. If the network has several criteria, this step joins them into one criterion (usually one of the original criteria) or two (cost and effectiveness).
		if (probNet.getInferenceOptions().getMultiCriteriaOptions().getMulticriteriaType()
				.equals(MulticriteriaOptions.Type.UNICRITERION)) {
			probNet = TaskUtilities.scaleUtilitiesUnicriterion(probNet);
		} else {
			probNet = TaskUtilities.scaleUtilitiesCostEffectiveness(probNet);
		}

		probNet = TaskUtilities.applyTransitionTime(probNet, isTemporal);
	}

	/**
	 * This procedure is used by all exact algorithms: variable elimination, clustering, arc reversal, etc. It consists of three steps:
	 * <p>
	 * 1. Absorb intermediate numeric nodes recursively, when possible.
	 * 2. Discretize the non-observed numeric variables.
	 * 3. Extend of the pre-resolution evidence for the new potentials.
	 */
	protected void exactAlgorithmsPreprocessing() {
		probNet = TaskUtilities.discretizeNonObservedNumericVariables(probNet, getPreResolutionEvidence());
		probNet = TaskUtilities.removeSuperValueNodes(probNet, getPreResolutionEvidence());
		// TODO - Implement: Extend ALL the evidence for the new potentials.

	}

	@Override protected List<NetworkType> getPossibleNetworkTypes() {
		List<NetworkType> possibleNetworkTypes = new ArrayList<>();
		possibleNetworkTypes.add(BayesianNetworkType.getUniqueInstance());
		possibleNetworkTypes.add(InfluenceDiagramType.getUniqueInstance());
		possibleNetworkTypes.add(MIDType.getUniqueInstance());
		possibleNetworkTypes.add(DecisionAnalysisNetworkType.getUniqueInstance());
		return possibleNetworkTypes;
	}

	@Override protected List<PNConstraint> getAdditionalConstraints() {
		List<PNConstraint> constraints = new ArrayList<>();
		constraints.add(new NoMixedParents());
		constraints.add(new NoSuperValueNode());
		return constraints;
	}

	public HeuristicFactory getHeuristicFactory() {
		return heuristicFactory;
	}

	public void setHeuristicFactory(HeuristicFactory heuristicFactory) {
		this.heuristicFactory = heuristicFactory;
	}

	protected EliminationHeuristic heuristicFactory(ProbNet markovNetworkInference, List<Variable> queryVariables,
			List<Variable> evidenceVariables, List<Variable> conditioningVariables,
			List<Variable> variablesToEliminate) {
		List<List<Variable>> projectedOrderVariables = BasicOperations
				.projectPartialOrder(this.probNet, queryVariables, evidenceVariables, conditioningVariables,
						variablesToEliminate);
		;
		return heuristicFactory.getHeuristic(markovNetworkInference, projectedOrderVariables);
	}

}
