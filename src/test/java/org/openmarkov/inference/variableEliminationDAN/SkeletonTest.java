package org.openmarkov.inference.variableEliminationDAN;

import java.io.DataOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import org.junit.Test;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.inference.PartialOrderDAN;

public class SkeletonTest {

	@Test
	public void testSkeletonDecideTestDAN() throws NodeNotFoundException, ProbNodeNotFoundException {
		
		//ProbNet dan = NetsFactory.buildDecideTestDAN();
		//ProbNet dan = NetsFactory.buildDiabetesDAN();
		//ProbNet dan = NetsFactory.buildThreePhasesOfTestsDAN();
		//ProbNet dan = NetsFactory.buildTwoPhasesOfTestsDAN(2);
		//ProbNet dan = NetsFactory.buildNTestsDAN(4);
		ProbNet dan = NetsFactory.buildDatingDAN();
	
		PartialOrderDAN order = new PartialOrderDAN(dan);
		
		//saveToFile(order.toStringForGraphviz(),"/home/manolo/partialorder.dot");
		
		Skeleton skeleton = new Skeleton(dan,order);
		
		saveToFile(skeleton.toStringForGraphviz(),"/home/manolo/skeleton.dot");
		
	}
	
	
	
	static void saveToFile(String content,String pathFile){
	DataOutputStream out=null;
		
		try {
			out = new DataOutputStream(
						 new FileOutputStream(pathFile));
		}
		catch (IOException e) {
			System.err.println("Couldn't open: "+pathFile);
			System.exit(-1);
		}
		
		
		
		System.out.print(content);
		try {
			out.writeBytes(content);
		}
		catch (IOException e) {
			System.err.println("Couldn't write in output");
			System.exit(-1);
		}
	}
	}
