package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.HashMap;

import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.IncompatibleEvidenceException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class VarElimination extends InferenceAlgorithm {

	public VarElimination(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		// TODO Auto-generated constructor stub
	}

	@Override
	public boolean isEvaluable(ProbNet probNet) {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public HashMap<Variable, TablePotential> getStrategy()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getGlobalUtility() throws NotEnoughMemoryException,
			IncompatibleEvidenceException, NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			ArrayList<Variable> variablesOfInterest)
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getJointProbability(ArrayList<Variable> variables)
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		// TODO Auto-generated method stub
		return null;
	}

}
