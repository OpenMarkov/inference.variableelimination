package org.openmarkov.inference.variableElimination;

import java.awt.Choice;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.Inference;
import org.openmarkov.core.inference.InferenceOptions;
import org.openmarkov.core.inference.StrategyUtilities;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.heuristic.simpleelimination.SimpleEliminationID;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeIDEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeIDEdit;

/** Variable elimination algorithm for influence diagrams keeping separated
 *  chance and utility potentials.
 * @author manuel
 * @author javier
 * @version 1.0
 * @since OpenMarkov 1.0
 * @see openmarkov.graphs.Graph
 * @see openmarkov.ce.MarkovDecisionNetwork */
public class VarEliminationID extends Inference {

	/** <code>MarkovDecisionNetwork</code> computed from <code>id</code> */
	private MarkovDecisionNetwork markovDecisionNetwork;

	/** <code>ArrayList</code> of <code>GTablePotential</code> of
	 * <code>Choice</code>. */
	private HashMap<Variable, GTablePotential<Choice>> optimalStrategy;
	
	/** Potentials saved for later explanation <code>ArrayList</code> of 
	 * <code>Potential</code>s. */
	private ArrayList<Potential> utilitiesHistory;
	
	protected PNESupport pNESupport;
	
	private ArrayList<Variable> eliminationOrder;
	
	// Constructor
	/** @param iDiagram <code>InfluenceDiagram</code>
	 * @param pNESupport <code>PNESupport</code> 
	 * @throws ConstraintViolationException 
	 * @throws NotEvaluableNetworkException */
	public VarEliminationID(ProbNet iDiagram, PNESupport pNESupport) 
	throws ConstraintViolationException, NotEvaluableNetworkException {
		super(iDiagram);
		this.iDiagram = iDiagram;
    	isEvaluated = false;
    	markovDecisionNetwork = null;
		if (pNESupport == null) {
			pNESupport = new PNESupport(iDiagram, false);
		}		
    	this.pNESupport = pNESupport;
    	optimalStrategy = new HashMap<Variable, GTablePotential<Choice>>(); 
    	utilitiesHistory = new ArrayList<Potential>();
	}
	
	// Methods
	/** @return Optimal decision values. A decision value is represented by an
	 *  integer that represents the option <code>ArrayList</code> of 
	 *  <code>GTablePotential</code> of <code>Choice</code>.
	 * @throws DoEditException 
	 * @throws CanNotDoEditException 
	 * @throws ConstraintViolationException 
	 * @throws WrongGraphStructureException 
	 * @throws NotEnoughMemoryException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 * @throws <code>Exception</code>. */
    public HashMap<Variable, GTablePotential<Choice>> optimalStrategy() 
    throws NotEnoughMemoryException, WrongGraphStructureException, 
    ConstraintViolationException, CanNotDoEditException, DoEditException, 
    NonProjectablePotentialException, WrongCriterionException { 
    	if (!isEvaluated) {
    		evaluate();
    	}
    	return optimalStrategy;
    }
    
    /** Returns the elimination order used during the evaluation */
    public ArrayList<Variable> getEliminationOrder() {
		return eliminationOrder;
	}
    
    /** @return maxExpectedUtility <code>double</code> 
     * @throws WrongGraphStructureException 
     * @throws NotEnoughMemoryException 
     * @throws DoEditException 
     * @throws CanNotDoEditException 
     * @throws ConstraintViolationException 
     * @throws WrongCriterionException 
     * @throws NonProjectablePotentialException 
     * @throws <code>Exception</code> */
	public TablePotential getMaxExpectedUtility() 
	throws NotEnoughMemoryException, WrongGraphStructureException, 
	ConstraintViolationException, CanNotDoEditException, DoEditException, 
	NonProjectablePotentialException, WrongCriterionException {
    	if (!isEvaluated) {
    		evaluate();
    	}
    	return new TablePotential(null, PotentialRole.UTILITY, 
    			new double[]{maxExpectedUtility});
	}
    
	/** Computes the optimal policy and the max expected utility 
	 * @throws WrongGraphStructureException 
	 * @throws NotEnoughMemoryException 
	 * @throws DoEditException 
	 * @throws CanNotDoEditException 
	 * @throws ConstraintViolationException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException */
	private void evaluate() 
	throws WrongGraphStructureException, NotEnoughMemoryException, 
	ConstraintViolationException, CanNotDoEditException, DoEditException, 
	NonProjectablePotentialException, WrongCriterionException {
		markovDecisionNetwork = new MarkovDecisionNetwork(iDiagram);
		addUtilities();

		EliminationHeuristic heuristic = 
			factoryHeuristic(markovDecisionNetwork); 

		eliminationOrder = new ArrayList<Variable>();

		// register the created heuristic as listener
		pNESupport.addUndoableEditListener(heuristic);

		Variable variableToDelete = heuristic.getVariableToDelete();
		while (variableToDelete != null) {
			NodeType nodeType = 
				iDiagram.getProbNode(variableToDelete).getNodeType();
			if (nodeType == NodeType.CHANCE) {
				eliminateChanceVariable(variableToDelete);
			} else {
				eliminateDecisionVariable(variableToDelete);
			}
			eliminationOrder.add(variableToDelete);
			variableToDelete = heuristic.getVariableToDelete();

		}
		isEvaluated = true;

		// removes the heuristic from pNESupport
		pNESupport.removeUndoableEditListener(heuristic);
	}

    /** Retrieves all the utilities, adds them, removes them from network and 
     * puts the addition in network 
     * @throws NotEnoughMemoryException */
	private void addUtilities() throws NotEnoughMemoryException {
		ArrayList<Potential> utilityPotentials = 
			markovDecisionNetwork.getPotentialsType(NodeType.UTILITY);
		if (utilityPotentials.size() > 1) {
			Potential newUtility = 
				DiscretePotentialOperations.sum(utilityPotentials);
			for(Potential oldUtilityPotential : utilityPotentials) {
				markovDecisionNetwork.removePotential(oldUtilityPotential);
			}
			markovDecisionNetwork.addPotential(newUtility);
		}
	}

	/** @param variableToDelete <code>Variable</code> 
	 * @throws CanNotDoEditException 
	 * @throws ConstraintViolationException 
	 * @throws DoEditException 
	 * @throws NotEnoughMemoryException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException */
	private void eliminateChanceVariable(Variable variableToDelete) 
	throws ConstraintViolationException, CanNotDoEditException,	DoEditException,
	NotEnoughMemoryException, NonProjectablePotentialException, 
	WrongCriterionException {
		CRemoveChanceNodeIDEdit edit = new CRemoveChanceNodeIDEdit(
			markovDecisionNetwork, variableToDelete, this);
		pNESupport.announceEdit(edit);
		pNESupport.doEdit(edit);
	}

	/** @param variableToDelete <code>Variable</code> 
	 * @throws CanNotDoEditException 
	 * @throws ConstraintViolationException 
	 * @throws DoEditException 
	 * @throws NotEnoughMemoryException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException */
	private void eliminateDecisionVariable(Variable variableToDelete)
	throws ConstraintViolationException, CanNotDoEditException, DoEditException,
	NotEnoughMemoryException, NonProjectablePotentialException, 
	WrongCriterionException {
		CRemoveDecisionNodeIDEdit edit = new CRemoveDecisionNodeIDEdit(
			markovDecisionNetwork, variableToDelete, utilitiesHistory, 
			this, optimalStrategy);
		pNESupport.announceEdit(edit);
		pNESupport.doEdit(edit);	
	}
	
	/** Creates an heuristic associated to <code>network</code>
	 * @param network <code>MarkovDecisionNetwork</code>
	 * @return <code>EliminationHeuristic</code> */
	private EliminationHeuristic factoryHeuristic(MarkovDecisionNetwork network)
	{
		EliminationHeuristic heuristic = new SimpleEliminationID(network);
        ((SimpleEliminationID)heuristic).setPartialOrder(
            	network.getPartialOrder());
        return heuristic;
    }

	/** @param maxExpectedUtility. <code>double</code> */
	public void setMaxExpectedUtility(double maxExpectedUtility) {
		this.maxExpectedUtility = maxExpectedUtility;
	}
	
	public String toString() {
		return this.getClass().getSimpleName();
	}

	@Override
	public HashMap<Variable, Potential> individualProbabilities(
			EvidenceCase evidence) throws NotEnoughMemoryException,
			NormalizeNullVectorException {
		return null;
	}

	@Override
	public HashMap<Variable, Potential> individualProbabilities(
			ArrayList<Variable> variablesOfInterest, EvidenceCase evidence)
			throws NotEnoughMemoryException, NormalizeNullVectorException {
		return null;
	}

	@Override
	public Potential joinProbability(ArrayList<Variable> variablesOfInterest,
			EvidenceCase evidence, InferenceOptions inferenceOptions) throws NotEnoughMemoryException,
			NormalizeNullVectorException {
		return null;
	}

	@Override
	public HashMap<Variable, Potential> getIndividualProbabilities(
			ArrayList<Variable> variablesOfInterest)
			throws NotEnoughMemoryException, NormalizeNullVectorException,
			DoEditException, ConstraintViolationException,
			CanNotDoEditException, NotEvaluableNetworkException,
			NonProjectablePotentialException, WrongCriterionException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected Collection<PNConstraint> getRequiredConstraints() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public StrategyUtilities getUtilityTables() {
		// TODO Auto-generated method stub
		return null;
	}
	
}
