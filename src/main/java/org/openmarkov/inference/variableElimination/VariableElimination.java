package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.openmarkov.core.inference.annotation.InferenceAnnotation;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NoFindingException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.PartialOrder;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.PotentialType;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;

import org.openmarkov.core.model.network.ProbNode;

@InferenceAnnotation(name="VariableElimination")
public class VariableElimination extends InferenceAlgorithm {
	
	/**
	 * @author manolo
	 * Indicates the state of the InferenceAlgorithm object.
	 * PRERESOLUTION indicates that the network has been edited and is prepared for any
	 * query.
	 * POSTRESOLUTION indicates that the policy of every decision in network has
	 * been calculated, and therefore queries about posterior probabilities and utilities
	 * are accepted.
	 *
	 */
	public enum InferenceState {
		PRERESOLUTION,
		POSTRESOLUTION
	}
	
	InferenceState inferenceState;
	
	
	/**
	 * @author manolo
	 * This type is used when invoking method 'performInference'.
	 * Purpose of the inference:
	 * STRATEGY_AND_MEU indicates the inference performed is aimed to calculate the strategy and the
	 * global utility (maximum expected utility)
	 * POSTERIOR_PROB indicates that the inference's objective is calculating some posterior probability
	 * POSTERIOR_UTIL indicates that the inference's objective is calculating some posterior utility
	 */
	public enum InferencePurpose {
		STRATEGY_AND_MEU,
		POSTERIOR_PROB,
		POSTERIOR_UTIL
}
	
	//** OUTPUTS OF THE RESOLUTION PHASE **//
	private HashMap<Variable, TablePotential> strategy;
	private TablePotential globalUtility;
	
	/** Set of network types where the algorithm can be applied. */
	private ArrayList<NetworkType> networkTypesApplicable;
	
	/** Set of additional constraints that the ProbNet must satisfy in conjunction with the constraints
	 * typical of the network types. Its initial value must be null, instead 
	 * of an empty ArrayList<PNCconstraint>, so that
	 * the method getRequiredConstraints of its child classes detect when this
	 * property has not been initialized */
	private ArrayList<PNConstraint> additionalConstraints;


	/**
	 * @return A new <code>ArrayList</code> of <code>PNConstraint</code>.
	 */
	protected ArrayList<PNConstraint> initializeAdditionalConstraints ()
    {
        return new ArrayList<PNConstraint> ();
    }


    /**
     * @return An <code>ArrayList</code> of <code>NetworkType</code> where the
     * algorithm can be applied: Bayesian networks and influence diagrams.
     */
    protected ArrayList<NetworkType> initializeNetworkTypesApplicable ()
    {
        ArrayList<NetworkType> networkTypes;
        networkTypes = new ArrayList<NetworkType> ();
        networkTypes.add (BayesianNetworkType.getUniqueInstance ());
        networkTypes.add (InfluenceDiagramType.getUniqueInstance ());
        return networkTypes;
    }
	
	/**
	 * @return  An <code>ArrayList</code> of <code>NetworkType</code> where the
     * algorithm can be applied: Bayesian networks and influence diagrams.
	 */
	protected final ArrayList<NetworkType> getNetworkTypesApplicable() {
		
		if (networkTypesApplicable==null){
			networkTypesApplicable = initializeNetworkTypesApplicable();
		}
		
		return networkTypesApplicable;
	}
	

	/**
	 * @return The additional constraints. If it is null then it is initialized.
	 */
	protected final Collection<PNConstraint> getAdditionalConstraints(){
			
			if (additionalConstraints==null){
				additionalConstraints = initializeAdditionalConstraints();
			}
			
			return additionalConstraints;
		}

	
	

	/* (non-Javadoc)
	 * @see org.openmarkov.core.inference.InferenceAlgorithm#isEvaluable(org.openmarkov.core.model.network.ProbNet)
	 */
	@Override
	public boolean isEvaluable(ProbNet probNet) {
		boolean isApplicable;
		
		ArrayList<NetworkType> networkTypes = initializeNetworkTypesApplicable();
		
		isApplicable = false;
		//Check that there is a network type applicable equal to type of probNet
		for (int i=0;(i<networkTypes.size())&&!isApplicable;i++){
			NetworkType auxType = networkTypes.get(i);
			isApplicable = (auxType == probNet.getNetworkType());
		}
		
		//Check that the probNet satisfies the specific constraints of the algorithm
		if (isApplicable){
			ArrayList<PNConstraint> additionalConstraints;
			additionalConstraints = initializeAdditionalConstraints();
			for (int i=0;(i<additionalConstraints.size())&&isApplicable;i++){
				isApplicable = additionalConstraints.get(i).checkProbNet(probNet);
			}
		}
		
		return isApplicable;
	}

	/**
	 * @param globalUtility
	 * Sets the field 'globalUtility'
	 */
	public void setGlobalUtility(TablePotential globalUtility) {
		this.globalUtility = globalUtility;
	}

	/**
	 * @param probNet
	 * @throws NotEvaluableNetworkException
	 * Constructor
	 */
	public VariableElimination(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		this.probNet = probNet.copy ();
        this.pNESupport = this.probNet.getPNESupport ();
        initializeEvidences();
        setInferenceStateAndInitializeStructures(InferenceState.PRERESOLUTION);
        
	}

	/**
	 * Initializes pre and post resolution evidences.
	 */
	private void initializeEvidences() {
		setPreResolutionEvidence(new EvidenceCase());
		setPostResolutionEvidence(new EvidenceCase());
	}

	
	/**
	 * @param state
	 * Sets the inference state and initialize the structures if the state is
	 * 'PRERESOLUTION'
	 */
	private void setInferenceStateAndInitializeStructures(
			InferenceState state) {

		inferenceState = state;
		switch(state){
		case PRERESOLUTION:
			strategy = new HashMap<Variable,TablePotential>();
			globalUtility = null;
			break;
		}
	}

	

	/* (non-Javadoc)
	 * @see org.openmarkov.core.inference.InferenceAlgorithm#getOptimizedPolicies()
	 */
	@Override
	public HashMap<Variable, TablePotential> getOptimizedPolicies()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		resolveNetworkIfPreResolutionState();
		return strategy;
	}
	
	
	/**
	 * @param network
	 * @param utilityVariable
	 * @return An auxiliary Cooper policy network for computing the posterior probabilities and utilities.
	 * If 'utilityVariable' is null then utility potentials are not included in the output network.
	 * Otherwise, only the utility function of 'utilityVariable' is included.
	 */
	private ProbNet constructAuxiliaryNetworkForPostResolution(ProbNet network, Variable utilityVariable) {
		
		ProbNet auxNet=null;
		boolean includeUtilities;
		ArrayList<Node> childrenOfDecision;
	
		if (hasOnlyChanceNodes(network)){
			//In Bayesian networks we do nothing: use the original network
			auxNet = network;
		}
		else{
			includeUtilities = utilityVariable!=null;
			try {
				auxNet = BasicOperations.removeSuperValueNodes(network,false,true,includeUtilities,utilityVariable);
			} catch (NotEnoughMemoryException e) {

				e.printStackTrace();
			} catch (NodeNotFoundException e) {

				e.printStackTrace();
			} catch (ProbNodeNotFoundException e) {
 
				e.printStackTrace();
			}
			
			//Change decision nodes by chance nodes whose probability potential
			//is given by the corresponding policy
			ArrayList<ProbNode> decisions = auxNet.getProbNodes(NodeType.DECISION);
			for (ProbNode decision:decisions){
				Variable varDecision = decision.getVariable();
				childrenOfDecision = auxNet.getProbNode(varDecision).getNode().getChildren();
				//Remove decision
				auxNet.removeProbNode(decision);
				//Create a chance node for the same variable
				auxNet.addVariable(varDecision, NodeType.CHANCE);
				
				//Add the links to the children (chance) of decision node
				ArrayList<ProbNode> probNodesChildrenOfDecision = ProbNet.getProbNodesOfNodes(childrenOfDecision);
				for (ProbNode child:probNodesChildrenOfDecision){
					NodeType type = child.getNodeType();
					if (type == NodeType.CHANCE){
						try {
							auxNet.addLink(varDecision,child.getVariable(),true);
						} catch (NodeNotFoundException e) {
							e.printStackTrace();
						}
					}
				}
				
				//Incoming Links for the variable
				TablePotential policy = getCurrentPolicy(varDecision);
				ArrayList<Variable> domainPolicy = policy.getVariables();
				domainPolicy.remove(varDecision);
				for (Variable varInDomain:domainPolicy){
					try {
						auxNet.addLink(varInDomain,varDecision,true);
					} catch (NodeNotFoundException e) {
						e.printStackTrace();
					}
				}
				
				//Potential probability for the variable
				auxNet.addPotential(policy);
			}
		}
		return auxNet;
	}
		
	   /**
	 * @param decision
	 * @return the policy existing for the decision. It can be (1) an imposed policy, or (2) a policy calculated
	 * when the network was evaluated.
	 */
	private TablePotential getCurrentPolicy(Variable decision) {
		TablePotential policy;
		policy = this.getImposedPolicy(decision);
		if (policy==null){
			policy = strategy.get(decision);
		}
		return policy;
	}

	
	/**
	 * @param network
	 * @return True if the network has only chance nodes.
	 */
	private static boolean hasOnlyChanceNodes(ProbNet network) {
		return (network.getVariables().size()==network.getVariables(NodeType.CHANCE).size());
	}

	    
    /**
     * Creates an heuristic associated to <code>network</code>
     * @param markovNetworkInference <code>MarkovDecisionNetwork</code>
	 * @param queryVariables 
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic factoryHeuristic (ProbNet markovNetworkInference, ArrayList<Variable> queryVariables, ArrayList<Variable> evidenceVariables,PartialOrder partialOrder)
    {
	    ArrayList<ArrayList<Variable>> projectedOrderVariables = partialOrder.projectPartialOrder(queryVariables,evidenceVariables);
	    
	    EliminationHeuristic heuristic = new SimpleElimination (markovNetworkInference,projectedOrderVariables);
	    return heuristic;
    }
	
   
	

	/**
	 * @throws WrongCriterionException
	 * @throws NotEnoughMemoryException
	 * @throws IncompatibleEvidenceException
	 * Resolves the network: Computes the optimized policies and the global utility.
	 * The new state is POSTRESOLUTION.
	 */
	private void resolveNetwork() throws WrongCriterionException, NotEnoughMemoryException, IncompatibleEvidenceException {
	      
	            ProbNet reducedProbNet = null;
				try {
					reducedProbNet = BasicOperations.removeSuperValueNodes (probNet, false, true,true,null);
				} catch (NotEnoughMemoryException e) {

					e.printStackTrace();
				} catch (NodeNotFoundException e) {

					e.printStackTrace();
				} catch (ProbNodeNotFoundException e) {

					e.printStackTrace();
				}
	            
	            try {
	            	globalUtility = performInference(reducedProbNet,InferencePurpose.STRATEGY_AND_MEU,new ArrayList<Variable>(),new EvidenceCase(getPreResolutionEvidence()));
				} catch (DoEditException e) {
					e.printStackTrace();
				} catch (ConstraintViolationException e) {
					e.printStackTrace();
				} catch (CanNotDoEditException e) {
					e.printStackTrace();
				} catch (NonProjectablePotentialException e) {
					e.printStackTrace();
				} catch (NormalizeNullVectorException e) {
					e.printStackTrace();
				}
	            inferenceState = InferenceState.POSTRESOLUTION;
		
	}
	
	
	
	/**
	 * This method has been designed to be used in both states:
	 * PRERESOLUTION and POSTRESOLUTION.
	 * It implements the basic variable elimination scheme.
	 * In PRESOLUTION state it computes the optimized policies and the global utility.
	 * In POSTRESOLUTION state it calculates the posterior probabilities and utilities.
	 *  
	 * @param network
	 * @throws WrongCriterionException 
	 */
	private TablePotential performInference(ProbNet network, InferencePurpose purpose,ArrayList<Variable> queryVariables,EvidenceCase evidence)
			throws NotEnoughMemoryException,
		    DoEditException,
		    ConstraintViolationException,
		    CanNotDoEditException,
		    NonProjectablePotentialException,
		    IncompatibleEvidenceException,
		    NormalizeNullVectorException, WrongCriterionException
	{
	    ProbNet markovNetworkInference = null;
		ProbNet prunedProbNet = null;
		PartialOrder partialOrder;
		Variable utilityVariable;
		ArrayList<TablePotential> projectedTablePotentials;
		TablePotential posteriorProbOrUtil;
		TablePotential utilFromElim = null;
		ArrayList<Variable> variablesToEliminate;
		EliminationHeuristic heuristic;
		int numVariablesToEliminate;
		int numVariablesEliminated;
		boolean isLastVariable;
		ArrayList<TablePotential> constantPotentials;

		switch (inferenceState) {
		case PRERESOLUTION:
			prunedProbNet = network;
			break;
		case POSTRESOLUTION:
			utilityVariable = (purpose == InferencePurpose.POSTERIOR_UTIL) ? queryVariables
					.get(0) : null;
			network = constructAuxiliaryNetworkForPostResolution(network,
					utilityVariable);
			// TODO Study how to prune the influence diagram when we want to calculate a posterior utility of a utility node
			prunedProbNet = (purpose == InferencePurpose.POSTERIOR_PROB) ? ProbNetOperations.getPruned(network,
					queryVariables, evidence): network;
			break;
		}

		removePotentialsMissingVariables(prunedProbNet);

		// builds a MarkovNet with the TablePotentials obtained when projecting
		// the potentials of the ProbNet according to the evidence
		// potentials have been projected while pruning
		posteriorProbOrUtil = null;
		if (purpose == InferencePurpose.POSTERIOR_PROB){
			removeUniformPotentials(prunedProbNet);
		}
		projectedTablePotentials = prunedProbNet
				.tableProjectPotentials(evidence);

		constantPotentials = removeConstantPotentials(projectedTablePotentials, purpose);
		markovNetworkInference = new MarkovDecisionNetwork(network,
				projectedTablePotentials);

		variablesToEliminate = prunedProbNet.getChanceAndDecisionVariables();
		variablesToEliminate.removeAll(queryVariables);
		variablesToEliminate.removeAll(evidence.getVariables());

		partialOrder = null;

		try {
			partialOrder = new PartialOrder(prunedProbNet);
		} catch (WrongGraphStructureException e) {
			e.printStackTrace();
		}
		((MarkovDecisionNetwork) markovNetworkInference).setPartialOrder(partialOrder);
		heuristic = factoryHeuristic(markovNetworkInference, queryVariables,
				evidence.getVariables(), partialOrder);

		// register the created heuristic as listener
		pNESupport.addUndoableEditListener(heuristic);
		Variable variableToDelete = heuristic.getVariableToDelete();
		numVariablesToEliminate = markovNetworkInference
				.getChanceAndDecisionVariables().size();
		if (purpose == InferencePurpose.POSTERIOR_PROB) {
			numVariablesToEliminate = numVariablesToEliminate
					- queryVariables.size();
		}
		numVariablesEliminated = 0;

		if (purpose == InferencePurpose.STRATEGY_AND_MEU) {
			strategy = new HashMap<Variable, TablePotential>();
		}

		while (variableToDelete != null) {
			isLastVariable = (numVariablesEliminated + 1 == numVariablesToEliminate);
			utilFromElim = eliminateVariable(variableToDelete, purpose, isLastVariable,
					markovNetworkInference,constantPotentials);
			numVariablesEliminated = numVariablesEliminated + 1;
			variableToDelete = heuristic.getVariableToDelete();
		}

		// removes the heuristic from pNESupport
		markovNetworkInference.getPNESupport().removeUndoableEditListener(
				heuristic);
		
		
		if (inferenceState == InferenceState.POSTRESOLUTION) {
			ArrayList<Potential> remainingPotentials = markovNetworkInference
					.getPotentials();
			ArrayList<Variable> emptyList = new ArrayList<Variable>();
			TablePotential multiplyAndEliminate = (TablePotential) DiscretePotentialOperations
					.multiplyAndEliminate(remainingPotentials, emptyList);
			if (purpose == InferencePurpose.POSTERIOR_PROB) {
				try {
					posteriorProbOrUtil = DiscretePotentialOperations
							.normalize(multiplyAndEliminate);
				} catch (NormalizeNullVectorException e) {
					throw new IncompatibleEvidenceException("Incompatible Evidence");
				}
			} 
		}
		
		if ((purpose == InferencePurpose.POSTERIOR_UTIL)||
				(purpose == InferencePurpose.STRATEGY_AND_MEU)) {
				ArrayList<Potential> utilityPotentials;
				utilityPotentials = new ArrayList<Potential>();
				utilityPotentials.addAll(markovNetworkInference.getPotentialsRole(PotentialRole.UTILITY));
				if (utilFromElim!=null){
					utilityPotentials.add(utilFromElim);
				}
				utilityPotentials.addAll(getUtilityPotentials(constantPotentials));
				posteriorProbOrUtil = DiscretePotentialOperations.sum(utilityPotentials);
		}
		
		if (purpose == InferencePurpose.STRATEGY_AND_MEU){
			completeStrategyWithUniformPoliciesIfNecessary();
		}
		
		return posteriorProbOrUtil;

}
		           

	
	/**
	 * Review the strategy to see if there are any decision whose policy is null, and then a uniform policy is assigned.
	 */
	private void completeStrategyWithUniformPoliciesIfNecessary() {
		
		for (Variable decision : probNet.getVariables(NodeType.DECISION)){
			if (this.getCurrentPolicy(decision)==null){
				ArrayList<Variable> variables;
				variables = new ArrayList<Variable>();
				variables.add(decision);
				for (Node node: probNet.getProbNode(decision).getNode().getParents()){
					try {
						variables.add(probNet.getProbNode(node).getVariable());
					} catch (ProbNodeNotFoundException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}
				try {
					strategy.put(decision, new TablePotential(variables,PotentialRole.CONDITIONAL_PROBABILITY));
				} catch (NotEnoughMemoryException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
			}
		}
		
	}


	/**
	 * @param prunedProbNet
	 * Eliminates Uniform potentials, because they are unnecessary for the inference
	 */
	private void removeUniformPotentials(ProbNet prunedProbNet) {
		ArrayList<ProbNode> probNodes = prunedProbNet.getProbNodes();
		
		for (ProbNode node:probNodes){
			ArrayList<Potential> potentials = node.getPotentials();
			for (Potential potential: potentials){
				if ((potential.getPotentialType() == PotentialType.UNIFORM)&&(potential.getPotentialRole()!=PotentialRole.UTILITY)){
					node.removePotential(potential);
				}
			}
		}
		
	}


	/**
	 * @param potentials
	 * @return The list of utility potentials from a list of potentials
	 */
	private ArrayList<TablePotential> getUtilityPotentials(
			ArrayList<TablePotential> potentials) {
		ArrayList<TablePotential> utilities;
		
		utilities = new ArrayList<TablePotential>();
		for (TablePotential potential : potentials){
			if (potential.getPotentialRole()==PotentialRole.UTILITY){
				utilities.add(potential);
			}
		}
		return utilities;
	}


	/**
	 * Removes those potentials have a variable that does not appear in the network. 
	 * @param prunedProbNet
	 */
	private void removePotentialsMissingVariables(ProbNet prunedProbNet) {
    	
    	ArrayList<Variable> variables = prunedProbNet.getVariables();
    	
    	ArrayList<Potential> potentials = prunedProbNet.getPotentials();
    	
    	for (int i=0;i<potentials.size();i++){
    		Potential auxPotential;
    		
    		auxPotential = potentials.get(i);
    		ArrayList<Variable> auxVariables = auxPotential.getVariables();
    		boolean removePotential = false;
    		for (int j=0;j<auxVariables.size()&&!removePotential;j++){
    			removePotential = !variables.contains(auxVariables.get(j));
    		}
    		if (removePotential){
    			prunedProbNet.removePotential(auxPotential);
    		}
    	}
    	
		
	}


	private TablePotential eliminateVariable(Variable variableToDelete, InferencePurpose purpose,boolean isLastVariable,
			ProbNet markovNetworkInference, ArrayList<TablePotential> constantPotentials) throws NotEnoughMemoryException, IncompatibleEvidenceException {
        
    	NodeType nodeType;
        CRemoveNodeVEEdit edit = null;
        
        nodeType = markovNetworkInference.getProbNode (variableToDelete).getNodeType ();
        
        switch (nodeType){
        case CHANCE:
        	 edit = new CRemoveChanceNodeVEEdit (markovNetworkInference,constantPotentials,purpose,
                     variableToDelete, this,
                     isLastVariable,inferenceState);
    		break;
        case DECISION:
        	 edit = new CRemoveDecisionNodeVEEdit (markovNetworkInference,constantPotentials,purpose,
                     variableToDelete, this,
                     isLastVariable,inferenceState);
        	 break;
        }
       	
		//pNESupport.announceEdit (edit);
		try {
			pNESupport.doEdit (edit);
		} catch (NotEnoughMemoryException e) {
			e.printStackTrace();
		} catch (DoEditException e) {
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			e.printStackTrace();
		} catch (WrongCriterionException e) {
			e.printStackTrace();
		}
		if (nodeType==NodeType.DECISION){
			TablePotential policy = edit.getPolicy();
			if (policy!=null){
			strategy.put(variableToDelete,policy);
			}
		}
		storeGlobalUtilityIfNecessary(isLastVariable,edit);
		TablePotential posteriorUtil = getPosteriorUtilityIfNecessary(isLastVariable,edit,purpose);
		return posteriorUtil;
		
        
    }
        
	private TablePotential getPosteriorUtilityIfNecessary(boolean isLastVariable,
			CRemoveNodeVEEdit edit, InferencePurpose purpose) {
		TablePotential posteriorUtility = null;
		if (isLastVariable&&purpose==InferencePurpose.POSTERIOR_UTIL){
			posteriorUtility = edit.getPosteriorUtility();
		}
		return posteriorUtility;
		
	}

    
    private void storeGlobalUtilityIfNecessary( boolean isLastVariable,CRemoveNodeVEEdit edit) {
		if (isLastVariable){
			setGlobalUtility(edit.getGlobalUtility());
		}
	}

	    
	@Override
	public TablePotential getGlobalUtility() throws NotEnoughMemoryException,
			IncompatibleEvidenceException {
		
		resolveNetworkIfPreResolutionState();
	
		return globalUtility;
	}
	
	
	public void resolveNetworkIfPreResolutionState() throws NotEnoughMemoryException, IncompatibleEvidenceException{
		if (inferenceState == InferenceState.PRERESOLUTION){
		try {
			resolveNetwork();
		} catch (WrongCriterionException e) {
			e.printStackTrace();
		}
		}
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws NotEnoughMemoryException, IncompatibleEvidenceException {
		
		ArrayList<Variable> variablesOfInterest = probNet.getVariables();
        HashMap<Variable, TablePotential> probs = null;
		try {
			probs = getIndividualProbabilitiesAndUtilitiesAfterFirstPrune(probNet,variablesOfInterest);
		} catch (DoEditException e) {
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			e.printStackTrace();
		} catch (NormalizeNullVectorException e) {
			throw new IncompatibleEvidenceException(e.getMessage());
		}
        return probs;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			ArrayList<Variable> variablesOfInterest)
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
	
		ProbNet prunedNet;
	
	 	HashMap<Variable, TablePotential> probs = null;
        ArrayList<Variable> unobservedVariablesOfInterest = new ArrayList<Variable>(variablesOfInterest);
        unobservedVariablesOfInterest.removeAll (getPostResolutionEvidence().getVariables());
        // Prune the nodes that are barren for all the queries
        if (hasOnlyChanceNodes(probNet)){
        	EvidenceCase evidence;
        	evidence = joinPreAndPostResolutionEvidence();
        	prunedNet = ProbNetOperations.getPruned (probNet, unobservedVariablesOfInterest, evidence);
        }
        else{
        	prunedNet = probNet;
        }
        
        try {
			probs = getIndividualProbabilitiesAndUtilitiesAfterFirstPrune (prunedNet, variablesOfInterest);
		} catch (DoEditException e) {
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			e.printStackTrace();
		}
        return probs;
	}

	
	private ArrayList<Variable> getVariables(ArrayList<Finding> evidence) {
		ArrayList<Variable> variables;
		
		variables = new ArrayList<Variable>();
		for (Finding auxFinding:evidence){
			variables.add(auxFinding.getVariable());
		}
		return variables;
	}

	/**
	 * resolves the network if it has some decision whose policy has to be calculated.
	 * @throws IncompatibleEvidenceException 
	 * @throws WrongCriterionException 
	 * @throws NotEnoughMemoryException 
	 * 
	 */
	private void resolveNetworkIfThereAreDecisionsWithoutPolicy() throws NotEnoughMemoryException, WrongCriterionException, IncompatibleEvidenceException {
		
		boolean thereAreDecWithoutPolicy;
		ArrayList<Variable> decisions = probNet.getVariables(NodeType.DECISION);
		
		thereAreDecWithoutPolicy = false;
		
		for (int i=0;(i<decisions.size())&&!thereAreDecWithoutPolicy;i++){
			thereAreDecWithoutPolicy = !hasImposedPolicy(decisions.get(i));
		}
		
		if (thereAreDecWithoutPolicy){
			resolveNetwork();
		}
	}
	
	

	@Override
	public TablePotential getJointProbability(ArrayList<Variable> variables)
			throws NotEnoughMemoryException, IncompatibleEvidenceException{
		TablePotential probs = null;
		try {
			probs = getJointProbabilityOrUtility(probNet,InferencePurpose.POSTERIOR_PROB,variables,new EvidenceCase(getPostResolutionEvidence()));
		} catch (DoEditException e) {
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			e.printStackTrace();
		} catch (NormalizeNullVectorException e) {
			throw new IncompatibleEvidenceException(e.getMessage());
		}
		return probs;
	}
	
	 /**
     * @param net
     * @param interestVariables
     * @return The individual probabilities for each interest variable. It assumes that the network
     * has been pruned if the interest variables are not all the variables in the network
     * @throws IncompatibleEvidenceException 
     * @throws NonProjectablePotentialException 
     * @throws NotEvaluableNetworkException 
     * @throws CanNotDoEditException 
     * @throws ConstraintViolationException 
     * @throws DoEditException 
     * @throws NormalizeNullVectorException 
     * @throws NotEnoughMemoryException 
     */
    private HashMap<Variable, TablePotential> getIndividualProbabilitiesAndUtilitiesAfterFirstPrune(ProbNet net,ArrayList<Variable> interestVariables) throws NotEnoughMemoryException, NormalizeNullVectorException, DoEditException, ConstraintViolationException, CanNotDoEditException, NotEvaluableNetworkException, NonProjectablePotentialException, IncompatibleEvidenceException{
    	HashMap<Variable,TablePotential> individualProbabilities;
    	
    	individualProbabilities = new HashMap<Variable,TablePotential>();
    	
    	EvidenceCase evidence = joinPreAndPostResolutionEvidence();
    	
    	boolean needToCheckIfEvidenceIsCompatible;
    	
    	needToCheckIfEvidenceIsCompatible = evidence.getFindings().size() == net.getChanceAndDecisionVariables().size();
    	
    	if (needToCheckIfEvidenceIsCompatible){
    		checkIfEvidenceIsCompatible(net,evidence);
    	}
	    for (Variable variable:interestVariables){
	    	individualProbabilities.put(variable,getIndividualProbabilityOrUtility(net,variable,evidence));
	    }
	    
    	return individualProbabilities;
    }
    
    private EvidenceCase joinPreAndPostResolutionEvidence() throws IncompatibleEvidenceException {
    	EvidenceCase evidence = new EvidenceCase(getPreResolutionEvidence());
    	try {
			evidence.addFindings(getPostResolutionEvidence().getFindings());
		} catch (InvalidStateException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    	return evidence;
	}


	/**
     * Checks if the evidence is compatible with the network (structure and potentials)
     * @param net
     * @param evidence
     * @throws NotEnoughMemoryException
     * @throws DoEditException
     * @throws ConstraintViolationException
     * @throws CanNotDoEditException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException
     * @throws NormalizeNullVectorException
     */
    private void checkIfEvidenceIsCompatible(ProbNet net,
			EvidenceCase evidence) throws NotEnoughMemoryException, DoEditException, ConstraintViolationException, CanNotDoEditException, NonProjectablePotentialException, IncompatibleEvidenceException, NormalizeNullVectorException {
		TablePotential pot = getJointProbabilityOrUtility(net,InferencePurpose.POSTERIOR_PROB,evidence.getVariables(),new EvidenceCase());
		if (pot.getValue(evidence)<=0.0){
			throw new IncompatibleEvidenceException("The probability of the introduced evidence is 0.0");
		}
	}


	/**
     * It is invoked from getIndividualProbabilities when a prune, common to all
     * the variables of interest, has been perform. This method performs, for
     * each variable of interest, a second pruning. The probabilities of the
     * variables with evidence are also returned by the method. These
     * probabilities can be set from the beginning with value 1.0 for the state
     * of the evidence and 0.0 for the other states
	 * @param evidence 
     * @param variablesOfInterest <code>ArrayList</code> of
     *            <code>Variable</code>.
     * @param evidence <code>EvidenceCase</code>.
     * @return the probabilities or each variable in a <code>HashMap</code> with
     *         <code>key = String</code> (variable name) and
     *         <code>value = Potential</code> identified by its name.
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     */
    protected TablePotential getIndividualProbabilityOrUtility (ProbNet net, Variable variable, EvidenceCase evidence)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException
    {	
    	InferencePurpose purpose = null;
    	NodeType nodeType = net.getProbNode(variable).getNodeType();
		switch (nodeType){
    	case UTILITY: case SV_SUM:
    		purpose = InferencePurpose.POSTERIOR_UTIL;
    		break;
    	default:
    		purpose = InferencePurpose.POSTERIOR_PROB;
    	}
         	
    	TablePotential individualProbability;
    	if (evidence.contains(variable)){
    		ArrayList<Variable> auxPotentialVariables = new ArrayList<Variable> ();
            auxPotentialVariables.add (variable);
            individualProbability = new TablePotential (auxPotentialVariables,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
            double[] auxValues = new double[variable.getNumStates ()];
            auxValues[evidence.getState (variable)] = 1.0;
            ((TablePotential)individualProbability).setValues (auxValues);
    	}
    	else{
	    	ArrayList<Variable> queryVariable = new ArrayList<Variable> (1);
	        queryVariable.add (variable);
	       	individualProbability = getJointProbabilityOrUtility (net, purpose,queryVariable, evidence);
    	}
        
    	return individualProbability;
    }
    

	/**
     * Prunes the <code>net</code> (which would probably has been pruned before in
     * the case of computation of marginal probabilities). After that, 
     * it projects the evidence in the pruned net and
     * eliminates the variables that does not belong to
     * <code>queryVariables</code> or to the <code>evidence</code> variables.
     * When this finishes the method multiplies the remaining potentials and
     * returns them.
	 * @param purpose 
     * @param queryVariables <code>ArrayList</code> of <code>Variable</code>.
     * @param evidence 
     * @param evidence <code>EvidenceCase</code>.
     * @return One potential with the <code>variablesOfInterest</code>
     *         probability table.
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws PotentialOperationException
     * @throws DoEditException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     * @throws NormalizeNullVectorException 
     * @throws NoFindingException
     */
    protected TablePotential getJointProbabilityOrUtility(ProbNet net, InferencePurpose purpose, ArrayList<Variable> queryVariables, EvidenceCase evidence)
        throws NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException,
        NormalizeNullVectorException
    {
    	
    	if (inferenceState==InferenceState.PRERESOLUTION){
    		try {
				resolveNetworkIfThereAreDecisionsWithoutPolicy();
			} catch (WrongCriterionException e) {
				e.printStackTrace();
			}
    		setInferenceStateAndInitializeStructures(InferenceState.POSTRESOLUTION);
    		
    	}
       TablePotential jointProbability = null;
	try {
		jointProbability = performInference(net,purpose,queryVariables,evidence);
	} catch (WrongCriterionException e) {
		e.printStackTrace();
	}
       return jointProbability;
    }
    
  
    /**
     * Removes constant potentials (only have one value in attribute values)
     * @param projectedTablePotentials
     * @param purpose 
     * @return A list of constant potentials removed from projectedTablePotentials
     * @throws IncompatibleEvidenceException 
     */
	private ArrayList<TablePotential> removeConstantPotentials(
			Collection<TablePotential> projectedTablePotentials,
			InferencePurpose purpose) throws IncompatibleEvidenceException {
		ArrayList<TablePotential> constantPotentials;
		boolean addToConstantPotentials;
		boolean includeInMDN;
		ArrayList<TablePotential> toRemove;

		constantPotentials = new ArrayList<TablePotential>();

		toRemove = new ArrayList<TablePotential>();
		for (TablePotential potential : projectedTablePotentials) {
			addToConstantPotentials = checkIfAddToConstantPotentials(potential);
			includeInMDN = checkIfIncludeInMarkovDecisionNetwork(potential);
			if (addToConstantPotentials){
				constantPotentials.add(potential);
			}
			if (!includeInMDN){
				toRemove.add(potential);
			}
		}
		for (TablePotential potential: toRemove){
			projectedTablePotentials.remove(potential);
		}
		
		return constantPotentials;
	}


	/**
	 * @param potential
	 * @return True if and only if the potential has to be added to the list of constant potentials.
	 * It also detects 0 in probability potentials and then throws IncompatibleEvidenceException
	 * @throws IncompatibleEvidenceException
	 */
	public static boolean checkIfAddToConstantPotentials(
			TablePotential potential) throws IncompatibleEvidenceException {
		PotentialRole role;
		boolean addPotential;

		if (potential != null) {
			role = potential.getPotentialRole();
			addPotential = false;
			int sizeVariables = potential.getVariables().size();
			if (role != PotentialRole.UTILITY) {
				if ((sizeVariables == 0) && (potential.values[0] == 0.0)) {
					throw new IncompatibleEvidenceException(
							"Incompatible Evidence");
				}
				addPotential = false;
			} else {
				addPotential = (sizeVariables == 0);
			}
		} else {
			addPotential = false;
		}
		return addPotential;

	}
	
	/**
	 * @param potential
	 * @return True if and only if the potential has to be added to the list of constant potentials.
	 * It also detects 0 in probability potentials and then throws IncompatibleEvidenceException
	 * @throws IncompatibleEvidenceException
	 */
	public static boolean checkIfIncludeInMarkovDecisionNetwork(TablePotential potential) {
		
		return ((potential!=null)&&(potential.getVariables().size()>0));
		
	}


}
