module org.openmarkov.inference.variableelimination {
	requires org.openmarkov.core;
	requires org.openmarkov.inference.heuristic;
	requires org.apache.logging.log4j;
	requires org.openmarkov.inference.heuristic.simpleelimination;
	
	exports org.openmarkov.inference.variableElimination;
	exports org.openmarkov.inference.variableElimination.tasks;

}
