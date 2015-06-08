/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openmarkov.core.action.CompoundPNEdit;
import org.openmarkov.core.exception.CostEffectivenessException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.MulticriteriaOptions.Type;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.inference.variableElimination.action.CERemoveChanceVariable;
import org.openmarkov.inference.variableElimination.action.CERemoveDecisionVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CreatePotentialUtility;
import org.openmarkov.inference.variableElimination.model.CEP;
import org.openmarkov.inference.variableElimination.operation.CEBaseOperations;
import org.openmarkov.inference.variableElimination.operation.CEPotentialOperation;


/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author marias
 */
public class VariableEliminationEssential extends InferenceAlgorithm{

	// Attributes
	/** Decision variables with their policies. */
	private HashMap<Variable, ? extends TablePotential> optimalStrategy;	
	
    private TablePotential globalUtility;
    
    private List<Variable> variablesToEliminate;
    
    private boolean eliminationPerformed;
    
    private boolean isBiCriteria;
    
    private boolean firstDecisionReached;

	private EliminationHeuristic heuristic;
	
	/** <code>MarkovDecisionNetwork</code> computed from an influence diagram */
	private MarkovDecisionNetwork markovDecisionNetwork;
	
	/** Minimum threshold by default. */
	protected static final double defLambdaMin = 0.0;
	
	/** Higher threshold by default. */
	protected static final double defLambdaMax = Double.POSITIVE_INFINITY;
	
	/** Minimum threshold applicable to this case. */
	protected double lambdaMin = defLambdaMin;
	
	/** Higher threshold applicable to this case. */
	protected double lambdaMax = defLambdaMax;
	
	/** <code>true</code> if has been computed the lambda intervals and the 
	 * maximal and the optimal policy for each decision in function of lambda.*/
	private boolean hasBeenEvaluated;
	
	private Variable lastDecision;
	
	// TODO Recordar que una CEP no es un TablePotential y la utilidad global puede ser un CEP o un float

    // Constructor
    /**
     * @param probNet
     * @param heuristic
     * @param variablesToEliminate
     * @throws NotEvaluableNetworkException 
     */
    public VariableEliminationEssential(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            List<Variable> variablesToEliminate) throws NotEvaluableNetworkException {
    	
        super(probNet);
        removeSuperValueNodes(this.probNet);
        
        markovDecisionNetwork = new MarkovDecisionNetwork(probNet);
        this.variablesToEliminate = getIntersectionWithVariablesInProbNet(variablesToEliminate, probNet);
        
        optimalStrategy = initializeStrategy();

        this.heuristic = heuristic;
        // TODO Use the method getEliminationHeuristic(.class) when the signature of the constructor changes.
        // this.heuristic = getEliminationHeuristi(heuristicClass);
        
        isBiCriteria = probNet.getInferenceOptions().getMultiCriteriaOptions().
        		getMulticriteriaType() == Type.COST_EFFECTIVENESS;
        firstDecisionReached = false;
        
        pNESupport = this.probNet.getPNESupport();
        pNESupport.addUndoableEditListener(heuristic);
    }

	// Methods
    public void performVariableElimination() throws IncompatibleEvidenceException {

        Variable variableToEliminate;
        while ((variableToEliminate = heuristic.getVariableToDelete()) != null) {
        	eliminateVariable(variableToEliminate);
        }
        eliminationPerformed = true;
    }

    /**
     * @param variableToDelete
     * @param isLastVariable
     * @param markovNetworkInference
     * @param decisionsUntilEnd
     * @return
     * @throws IncompatibleEvidenceException
     */
    private void eliminateVariable(Variable variableToDelete) 
            		throws IncompatibleEvidenceException {

        NodeType nodeType = probNet.getNode(variableToDelete).getNodeType();

        CompoundPNEdit edit = null;
        if (nodeType == NodeType.CHANCE) {
        	if (isBiCriteria && firstDecisionReached) {
        		edit = new CERemoveChanceVariable(markovDecisionNetwork, variableToDelete);
        	}
        	else {
                edit = new CRemoveChanceNodeVEEdit(markovDecisionNetwork, variableToDelete);        		
        	}
        } else if (nodeType == NodeType.DECISION) {
        	if (isBiCriteria) {
        		if (!firstDecisionReached) { // Convert to Cost-effectiveness network
        			optimalStrategy = new HashMap<Variable, GTablePotential<CEP>>();
        			
        			firstDecisionReached = true;
        		}
        		edit = new CERemoveDecisionVariable(markovDecisionNetwork, variableToDelete, optimalStrategy);
        	}
        	else {
        		edit = new CRemoveDecisionNodeVEEdit(markovDecisionNetwork, variableToDelete);
        	}
        }

        try {
        	markovDecisionNetwork.getPNESupport().doEdit(edit);
        } catch (DoEditException | NonProjectablePotentialException | WrongCriterionException e) {
            e.printStackTrace();  
        }
    }
    
    // TODO Move this method to CEPotentialOperation
    /**
     * @param probNet
     */
    private void removeSuperValueNodes(ProbNet probNet) {
		List<Node> utilityNodes = probNet.getNodes(NodeType.UTILITY);
		List<Node> utilityNodesWithoutChildren = CEPotentialOperation.getUtilitiesWithoutChildren(utilityNodes);
    	if (isBiCriteria) {
    		CEPotentialOperation.removeSuperValueNodes(CEBaseOperations.filterCostNodes(utilityNodesWithoutChildren), probNet);
    		CEPotentialOperation.removeSuperValueNodes(CEBaseOperations.filterEffectivenessNodes(utilityNodesWithoutChildren), probNet);
    	} else {
    		CEPotentialOperation.removeSuperValueNodes(utilityNodesWithoutChildren, probNet);
    	}
	}

	/**
	 * @return <code>HashMap</code> of <code>Variable</code> and some type of <code>TablePotential</code>
	 */
	private HashMap<Variable, ? extends TablePotential> initializeStrategy() {
		HashMap<Variable, ? extends TablePotential> strategy;
		if (isBiCriteria) {
			strategy = new HashMap<Variable, GTablePotential<CEP>>();
		} else { 
			strategy = new HashMap<Variable, TablePotential>();
		}
		return strategy;
	}

	private void createCEDataStructures() throws NotEvaluableNetworkException {
		
		// Prepare network. It needs two utilities: cost and effectiveness. Otherwise the network is not evaluable.
		markovDecisionNetwork = CEPotentialOperation.getCostEffectivenessNetwork(markovDecisionNetwork);
			
		// Now the probNet (attribute) is the influence diagram.
		try {
			markovDecisionNetwork = CreatePotentialUtility.getInitializedID(markovDecisionNetwork,lambdaMin, lambdaMax);
		} catch (CostEffectivenessException e) {
			throw new NotEvaluableNetworkException(e.getMessage());
		}
//		markovDecisionNetwork = new MarkovDecisionNetwork(initializedID);
		optimalStrategy = new HashMap<Variable, GTablePotential<CEP>>();
	}
	


    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

    // TODO This method must be used in the future when the signature of the constructor changes the EliminationHeuristic parameter by a .class object.
    /**
     * Creates an <code>EliminationHeuristic</code> object given the <code>Class</code> of an 
     * elimination heuristic, the <code>probNet</code> and the <code>List</code> of <code>List</code>
     * of <code>variables</code> in <code>variablesToEliminate</code>
     * @param heuristicClass. <code>Class</code>
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic getEliminationHeuristic(Class heuristicClass) {
    	EliminationHeuristic eliminationHeuristic = null;
    	try {
    		eliminationHeuristic = (EliminationHeuristic)heuristicClass.getConstructor(ProbNet.class, List.class).
    				newInstance(probNet, variablesToEliminate);
		} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException
				| NoSuchMethodException | SecurityException e) {
			e.printStackTrace();
		}
    	return eliminationHeuristic;
    }

	@Override
	public Intervention getOptimalStrategy()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Potential getOptimizedPolicy(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public Potential getExpectedUtilities(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getGlobalUtility()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			List<Variable> variablesOfInterest)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getJointProbability(List<Variable> variables)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		
		Set<Variable> remainingSetOfVariables = new HashSet<Variable>(markovDecisionNetwork.getVariables(NodeType.CHANCE));
		remainingSetOfVariables.retainAll(variables);
		
		List<TablePotential> conditionalProbabilityPotentials = new ArrayList<TablePotential>();
		for (Potential potential : markovDecisionNetwork.getPotentialsByRole(PotentialRole.CONDITIONAL_PROBABILITY)) {
			conditionalProbabilityPotentials.add((TablePotential)potential);
		}

		TablePotential joinProbability = null;
		try {
			joinProbability = (TablePotential) PotentialOperations.multiplyAndMarginalize(
					conditionalProbabilityPotentials, new ArrayList<Variable>(remainingSetOfVariables));
		} catch (PotentialOperationException e) {
			throw new UnexpectedInferenceException(e.getMessage());
		}
		return joinProbability;
	}
    
    /**
     * @param variables. <code>Collection</code> of <code>Variable</code>s.
     * @param probNet
     * @return List of variables to eliminate that are included in <code>probNet</code>.
     */
    private List<Variable> getIntersectionWithVariablesInProbNet(
    		Collection<Variable> variables,
            ProbNet probNet) {
    	HashSet<Variable> intersection = new HashSet<Variable>(variables);
        HashSet<Variable> networkVariables = new HashSet<Variable>(probNet.getVariables());
        intersection.retainAll(networkVariables);
        return new ArrayList<Variable>(intersection);
    }

}