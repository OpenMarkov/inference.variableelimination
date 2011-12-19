/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableElimination;


import org.junit.runner.RunWith;
import org.junit.runners.Suite;

import junit.framework.JUnit4TestAdapter;
import junit.framework.Test;



	
	@RunWith(Suite.class)
	@Suite.SuiteClasses({
		VarEliminationBNTest.class
	})

	/** @author mluque */
	public class VarEliminationTests {
		
		/** Max error allowed in floating point operations.
		 *  Public scope for use in all tests. */
		public static final double maxError = 0.0001;

	    /** Runs the test suite using the textual runner. */
	    public static void main(String[] args) {
	        junit.textui.TestRunner.run(suite());
	    }

		public static Test suite() {
			return new JUnit4TestAdapter(VarEliminationTests.class);
		}

	}


