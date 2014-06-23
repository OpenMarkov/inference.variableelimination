package org.openmarkov.inference.variableElimination.action;

import java.util.ArrayList;
import java.util.List;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit.PotentialsAfterElimination;

@SuppressWarnings("serial")
/** Removes a chance node in a variable elimination algorithm.
 * This Edit class is valid for Bayesian networks and influence diagrams.
 * */
public class CRemoveChanceNodeVEEdit extends CRemoveNodeVEEdit {

	public CRemoveChanceNodeVEEdit(MarkovDecisionNetwork probNet, 
			InferencePurpose purpose, Variable variableToDelete, boolean isLastVariable,
			InferenceState inferenceState) {

		super(probNet, purpose, variableToDelete, isLastVariable,
				inferenceState);
	}

	public CRemoveChanceNodeVEEdit(MarkovDecisionNetwork probNet, InferencePurpose purpose, Variable variableToDelete, InferenceState inferenceState) {

		this(probNet, purpose, variableToDelete, false, inferenceState);
	}

	@Override
	protected TablePotential marginalizePotentials(List<TablePotential> potentials) {

		return DiscretePotentialOperations.multiplyAndMarginalize(potentials, variable);
	}

	@Override
	public String toString() {
		return new String("CRemoveChanceNodeVEEdit: " + variable);
	}
	
	  
    /**
     * 
     * @param purpose
     * @param probPotentialsVariable
     * @param utilityPotentialsVariable
     * @return
     * @throws DivideByZeroException 
     */
/*	@Override
    protected PotentialsAfterElimination multiplyAndEliminatePotentials(InferencePurpose purpose,
            List<TablePotential> probPotentialsVariable,
            List<TablePotential> utilityPotentialsVariable) {
		TablePotential newProbPotential;
		TablePotential newUtilPotential;
        PotentialsAfterElimination newPotentials = new PotentialsAfterElimination();

        List<TablePotential> potentials = new ArrayList<>();
        potentials.addAll(probPotentialsVariable);
        potentials.addAll(utilityPotentialsVariable);
        List<TablePotential> potentialsAfterElim = DiscretePotentialOperations.sumOutVariable(variable, potentials);
        
        List<TablePotential> outputProbPotentials = new ArrayList<>();
        List<TablePotential> outputUtilPotentials = new ArrayList<>();
        DiscretePotentialOperations. classifyProbabilityAndUtilityPotentials(potentialsAfterElim,outputProbPotentials,outputUtilPotentials);
        
        newProbPotential = calculateNewPotentialAfterMarginalize(outputProbPotentials);
        newPotentials.setProbabilityPotential(newProbPotential);
                
        newUtilPotential = calculateNewPotentialAfterMarginalize(outputUtilPotentials);
        newPotentials.setUtilityPotential(newUtilPotential);
        return newPotentials;
    }
*/
	/**
	 * @param outputProbPotentials
	 * @return
	 */
	private TablePotential calculateNewPotentialAfterMarginalize(
			List<TablePotential> outputPotentials) {
		return ((outputPotentials!=null)&&(outputPotentials.size()>0))?
				outputPotentials.get(0):null;
	}

}
