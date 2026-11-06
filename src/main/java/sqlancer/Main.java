/*
 * Decompiled with CFR 0.152.
 */
package sqlancer;

import com.beust.jcommander.JCommander;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.attribute.FileAttribute;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.ServiceLoader;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import sqlancer.ASTBasedReducer;
import sqlancer.DBMSSpecificOptions;
import sqlancer.DatabaseProvider;
import sqlancer.GlobalState;
import sqlancer.IgnoreMeException;
import sqlancer.MainOptions;
import sqlancer.Randomly;
import sqlancer.Reproducer;
import sqlancer.SQLancerDBConnection;
import sqlancer.StateToReproduce;
import sqlancer.StatementReducer;
import sqlancer.common.log.Loggable;
import sqlancer.common.query.Query;
import sqlancer.common.query.SQLancerResultSet;
import sqlancer.mysql.MySQLProvider;

public final class Main {
    public static final File LOG_DIRECTORY = new File("logs");
    public static volatile AtomicLong nrQueries = new AtomicLong();
    public static volatile AtomicLong nrDatabases = new AtomicLong();
    public static volatile AtomicLong nrSuccessfulActions = new AtomicLong();
    public static volatile AtomicLong nrUnsuccessfulActions = new AtomicLong();
    public static volatile AtomicLong threadsShutdown = new AtomicLong();
    static boolean progressMonitorStarted;

    private Main() {
    }

    public static void main(String[] args) {
        System.exit(Main.executeMain(args));
    }

    public static int executeMain(String ... args) throws AssertionError {
        List<DatabaseProvider<?, ?, ?>> providers = Main.getDBMSProviders();
        HashMap nameToProvider = new HashMap();
        final MainOptions options = new MainOptions();
        JCommander.Builder commandBuilder = JCommander.newBuilder().addObject(options);
        for (DatabaseProvider<?, ?, ?> provider : providers) {
            String name = provider.getDBMSName();
            DBMSExecutorFactory executorFactory = new DBMSExecutorFactory(provider, options);
            commandBuilder = commandBuilder.addCommand(name, executorFactory.getCommand(), new String[0]);
            nameToProvider.put(name, executorFactory);
        }
        JCommander jc = commandBuilder.programName("SQLancer").build();
        jc.parse(args);
        if (jc.getParsedCommand() == null || options.isHelp()) {
            jc.usage();
            return options.getErrorExitCode();
        }
        Randomly.initialize(options);
        if (options.printProgressInformation()) {
            Main.startProgressMonitor();
            if (options.printProgressSummary()) {
                Runtime.getRuntime().addShutdownHook(new Thread(new Runnable(){

                    @Override
                    public void run() {
                        System.out.println("Overall execution statistics");
                        System.out.println("============================");
                        System.out.println(this.formatInteger(nrQueries.get()) + " queries");
                        System.out.println(this.formatInteger(nrDatabases.get()) + " databases");
                        System.out.println(this.formatInteger(nrSuccessfulActions.get()) + " successfully-executed statements");
                        System.out.println(this.formatInteger(nrUnsuccessfulActions.get()) + " unsuccessfuly-executed statements");
                    }

                    private String formatInteger(long intValue) {
                        if (intValue > 1000L) {
                            return String.format("%,9dk", intValue / 1000L);
                        }
                        return String.format("%,10d", intValue);
                    }
                }));
            }
        }
        final ExecutorService execService = Executors.newFixedThreadPool(options.getNumberConcurrentThreads());
        final DBMSExecutorFactory executorFactory = (DBMSExecutorFactory)nameToProvider.get(jc.getParsedCommand());
        if (options.performConnectionTest()) {
            try {
                executorFactory.getDBMSExecutor(options.getDatabasePrefix() + "connectiontest", new Randomly()).testConnection();
            }
            catch (Exception e) {
                System.err.println("SQLancer failed creating a test database, indicating that SQLancer might have failed connecting to the DBMS. In order to change the username, password, host and port, you can use the --username, --password, --host and --port options.\n\n");
                e.printStackTrace();
                return options.getErrorExitCode();
            }
        }
        final AtomicBoolean someOneFails = new AtomicBoolean(false);
        for (int i = 0; i < options.getTotalNumberTries(); ++i) {
            final String databaseName = options.getDatabasePrefix() + i;
            final long seed = options.getRandomSeed() == -1L ? System.currentTimeMillis() + (long)i : options.getRandomSeed() + (long)i;
            execService.execute(new Runnable(){

                @Override
                public void run() {
                    Thread.currentThread().setName(databaseName);
                    this.runThread(databaseName);
                }

                /*
                 * WARNING - Removed try catching itself - possible behaviour change.
                 */
                private void runThread(String databaseName2) {
                    Randomly r = new Randomly(seed);
                    try {
                        int maxNrDbs = options.getMaxGeneratedDatabases();
                        for (int i = 0; i < maxNrDbs || maxNrDbs == -1; ++i) {
                            Boolean continueRunning = this.run(options, execService, executorFactory, r, databaseName2);
                            if (continueRunning.booleanValue()) continue;
                            someOneFails.set(true);
                            break;
                        }
                    }
                    finally {
                        threadsShutdown.addAndGet(1L);
                        if (threadsShutdown.get() == (long)options.getTotalNumberTries()) {
                            execService.shutdown();
                        }
                    }
                }

                /*
                 * WARNING - Removed try catching itself - possible behaviour change.
                 */
                private boolean run(MainOptions options2, ExecutorService execService2, DBMSExecutorFactory<?, ?, ?> executorFactory2, Randomly r, String databaseName2) {
                    DBMSExecutor<?, ?, ?> executor = executorFactory2.getDBMSExecutor(databaseName2, r);
                    try {
                        executor.run();
                        boolean bl = true;
                        return bl;
                    }
                    catch (IgnoreMeException e) {
                        boolean e2 = true;
                        return e2;
                    }
                    catch (Throwable reduce) {
                        reduce.printStackTrace();
                        executor.getStateToReproduce().exception = reduce.getMessage();
                        executor.getLogger().logFileWriter = null;
                        File bugReport = executor.getLogger().logException(reduce, executor.getStateToReproduce());
                        if (bugReport != null) {
                            executor.getLogger().discardCurrentLog();
                            System.err.println("Potential bug report written to " + bugReport.getPath());
                        }
                        boolean bl = false;
                        return bl;
                    }
                    finally {
                        try {
                            if (options2.logEachSelect()) {
                                if (executor.getLogger().currentFileWriter != null) {
                                    executor.getLogger().currentFileWriter.close();
                                }
                                executor.getLogger().currentFileWriter = null;
                            }
                        }
                        catch (IOException e) {
                            e.printStackTrace();
                        }
                    }
                }
            });
        }
        try {
            if (options.getTimeoutSeconds() == -1) {
                execService.awaitTermination(Long.MAX_VALUE, TimeUnit.DAYS);
            } else {
                execService.awaitTermination(options.getTimeoutSeconds(), TimeUnit.SECONDS);
            }
        }
        catch (InterruptedException e) {
            e.printStackTrace();
        }
        return someOneFails.get() ? options.getErrorExitCode() : 0;
    }

    static List<DatabaseProvider<?, ?, ?>> getDBMSProviders() {
        ArrayList providers = new ArrayList();
        ServiceLoader<DatabaseProvider> loader = ServiceLoader.load(DatabaseProvider.class);
        for (DatabaseProvider provider : loader) {
            providers.add(provider);
        }
        Main.checkForIssue799(providers);
        return providers;
    }

    private static void checkForIssue799(List<DatabaseProvider<?, ?, ?>> providers) {
        if (providers.isEmpty()) {
            System.err.println("No DBMS implementations (i.e., instantiations of the DatabaseProvider class) were found. You likely ran into an issue described in https://github.com/sqlancer/sqlancer/issues/799. As a workaround, I now statically load all supported providers as of June 7, 2023.");
            providers.add(new MySQLProvider());
        }
    }

    private static synchronized void startProgressMonitor() {
        if (progressMonitorStarted) {
            return;
        }
        progressMonitorStarted = true;
        ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(1);
        scheduler.scheduleAtFixedRate(new Runnable(){
            private long timeMillis = System.currentTimeMillis();
            private long lastNrQueries;
            private long lastNrDbs;

            @Override
            public void run() {
                long elapsedTimeMillis = System.currentTimeMillis() - this.timeMillis;
                long currentNrQueries = nrQueries.get();
                long nrCurrentQueries = currentNrQueries - this.lastNrQueries;
                double throughput = (double)nrCurrentQueries / ((double)elapsedTimeMillis / 1000.0);
                long currentNrDbs = nrDatabases.get();
                long nrCurrentDbs = currentNrDbs - this.lastNrDbs;
                double throughputDbs = (double)nrCurrentDbs / ((double)elapsedTimeMillis / 1000.0);
                long successfulStatementsRatio = (long)(100.0 * (double)nrSuccessfulActions.get() / (double)(nrSuccessfulActions.get() + nrUnsuccessfulActions.get()));
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm:ss");
                Date date = new Date();
                System.out.println(String.format("[%s] Executed %d queries (%d queries/s; %.2f/s dbs, successful statements: %2d%%). Threads shut down: %d.", dateFormat.format(date), currentNrQueries, (int)throughput, throughputDbs, successfulStatementsRatio, threadsShutdown.get()));
                this.timeMillis = System.currentTimeMillis();
                this.lastNrQueries = currentNrQueries;
                this.lastNrDbs = currentNrDbs;
            }
        }, 5L, 5L, TimeUnit.SECONDS);
    }

    static {
        System.setProperty("org.slf4j.simpleLogger.defaultLogLevel", "ERROR");
        if (!LOG_DIRECTORY.exists()) {
            LOG_DIRECTORY.mkdir();
        }
    }

    public static class DBMSExecutorFactory<G extends GlobalState<O, ?, C>, O extends DBMSSpecificOptions<?>, C extends SQLancerDBConnection> {
        private final DatabaseProvider<G, O, C> provider;
        private final MainOptions options;
        private final O command;

        public DBMSExecutorFactory(DatabaseProvider<G, O, C> provider, MainOptions options) {
            this.provider = provider;
            this.options = options;
            this.command = this.createCommand();
        }

        private O createCommand() {
            try {
                return (O)((DBMSSpecificOptions)this.provider.getOptionClass().getDeclaredConstructor(new Class[0]).newInstance(new Object[0]));
            }
            catch (Exception e) {
                throw new AssertionError((Object)e);
            }
        }

        public O getCommand() {
            return this.command;
        }

        public DBMSExecutor<G, O, C> getDBMSExecutor(String databaseName, Randomly r) {
            try {
                return new DBMSExecutor((DatabaseProvider)this.provider.getClass().getDeclaredConstructor(new Class[0]).newInstance(new Object[0]), this.options, this.command, databaseName, r);
            }
            catch (Exception e) {
                throw new AssertionError((Object)e);
            }
        }

        public DatabaseProvider<G, O, C> getProvider() {
            return this.provider;
        }
    }

    public static class DBMSExecutor<G extends GlobalState<O, ?, C>, O extends DBMSSpecificOptions<?>, C extends SQLancerDBConnection> {
        private final DatabaseProvider<G, O, C> provider;
        private final MainOptions options;
        private final O command;
        private final String databaseName;
        private StateLogger logger;
        private StateToReproduce stateToRepro;
        private final Randomly r;

        public DBMSExecutor(DatabaseProvider<G, O, C> provider, MainOptions options, O dbmsSpecificOptions, String databaseName, Randomly r) {
            this.provider = provider;
            this.options = options;
            this.databaseName = databaseName;
            this.command = dbmsSpecificOptions;
            this.r = r;
        }

        private G createGlobalState() {
            try {
                return (G)((GlobalState)this.provider.getGlobalStateClass().getDeclaredConstructor(new Class[0]).newInstance(new Object[0]));
            }
            catch (Exception e) {
                throw new AssertionError((Object)e);
            }
        }

        public O getCommand() {
            return this.command;
        }

        public void testConnection() throws Exception {
            G state = this.getInitializedGlobalState(this.options.getRandomSeed());
            C con = this.provider.createDatabase(state);
            if (con != null) {
                con.close();
            }
        }

        public void run() throws Exception {
            block17: {
                G state = this.createGlobalState();
                this.stateToRepro = this.provider.getStateToReproduce(this.databaseName);
                this.stateToRepro.seedValue = this.r.getSeed();
                ((GlobalState)state).setState(this.stateToRepro);
                this.logger = new StateLogger(this.databaseName, this.provider, this.options);
                ((GlobalState)state).setRandomly(this.r);
                ((GlobalState)state).setDatabaseName(this.databaseName);
                ((GlobalState)state).setMainOptions(this.options);
                ((GlobalState)state).setDbmsSpecificOptions(this.command);
                try (C con = this.provider.createDatabase(state);){
                    QueryManager manager = new QueryManager(state);
                    try {
                        this.stateToRepro.databaseVersion = con.getDatabaseVersion();
                    }
                    catch (Exception exception) {
                        // empty catch block
                    }
                    ((GlobalState)state).setConnection(con);
                    ((GlobalState)state).setStateLogger(this.logger);
                    ((GlobalState)state).setManager(manager);
                    if (this.options.logEachSelect()) {
                        this.logger.writeCurrent(((GlobalState)state).getState());
                    }
                    Reproducer<G> reproducer = null;
                    reproducer = this.provider.generateAndTestDatabase(state);
                    if (this.options.logEachSelect()) {
                        try {
                            this.logger.getCurrentFileWriter().close();
                            this.logger.currentFileWriter = null;
                        }
                        catch (IOException e) {
                            throw new AssertionError((Object)e);
                        }
                    }
                    if (this.options.reduceAST() && !this.options.useReducer()) {
                        throw new AssertionError((Object)"To reduce AST, use-reducer option must be enabled first");
                    }
                    if (!this.options.useReducer()) break block17;
                    if (reproducer == null) {
                        this.logger.getReduceFileWriter().write("current oracle does not support experimental reducer.");
                        throw new IgnoreMeException();
                    }
                    G newGlobalState = this.createGlobalState();
                    ((GlobalState)newGlobalState).setState(this.stateToRepro);
                    ((GlobalState)newGlobalState).setRandomly(this.r);
                    ((GlobalState)newGlobalState).setDatabaseName(this.databaseName);
                    ((GlobalState)newGlobalState).setMainOptions(this.options);
                    ((GlobalState)newGlobalState).setDbmsSpecificOptions(this.command);
                    QueryManager newManager = new QueryManager(newGlobalState);
                    ((GlobalState)newGlobalState).setStateLogger(new StateLogger(this.databaseName, this.provider, this.options));
                    ((GlobalState)newGlobalState).setManager(newManager);
                    StatementReducer<G, O, C> reducer = new StatementReducer<G, O, C>(this.provider);
                    reducer.reduce(state, reproducer, newGlobalState);
                    if (this.options.reduceAST()) {
                        ASTBasedReducer<G, O, C> astBasedReducer = new ASTBasedReducer<G, O, C>(this.provider);
                        astBasedReducer.reduce(state, reproducer, newGlobalState);
                    }
                    try {
                        this.logger.getReduceFileWriter().close();
                        this.logger.reduceFileWriter = null;
                    }
                    catch (IOException e) {
                        throw new AssertionError((Object)e);
                    }
                    throw new AssertionError((Object)"Found a potential bug, please check reducer log for detail.");
                }
            }
        }

        private G getInitializedGlobalState(long seed) {
            G state = this.createGlobalState();
            this.stateToRepro = this.provider.getStateToReproduce(this.databaseName);
            this.stateToRepro.seedValue = seed;
            ((GlobalState)state).setState(this.stateToRepro);
            this.logger = new StateLogger(this.databaseName, this.provider, this.options);
            Randomly r = new Randomly(seed);
            ((GlobalState)state).setRandomly(r);
            ((GlobalState)state).setDatabaseName(this.databaseName);
            ((GlobalState)state).setMainOptions(this.options);
            ((GlobalState)state).setDbmsSpecificOptions(this.command);
            return state;
        }

        public StateLogger getLogger() {
            return this.logger;
        }

        public StateToReproduce getStateToReproduce() {
            return this.stateToRepro;
        }
    }

    public static class QueryManager<C extends SQLancerDBConnection> {
        private final GlobalState<?, ?, C> globalState;

        QueryManager(GlobalState<?, ?, C> globalState) {
            this.globalState = globalState;
        }

        public boolean execute(Query<C> q, String ... fills) throws Exception {
            boolean success = q.execute(this.globalState, fills);
            nrSuccessfulActions.addAndGet(1L);
            if (this.globalState.getOptions().loggerPrintFailed() || success) {
                this.globalState.getState().logStatement(q);
            }
            return success;
        }

        public SQLancerResultSet executeAndGet(Query<C> q, String ... fills) throws Exception {
            this.globalState.getState().logStatement(q);
            SQLancerResultSet result = q.executeAndGet(this.globalState, fills);
            nrSuccessfulActions.addAndGet(1L);
            return result;
        }

        public void incrementSelectQueryCount() {
            nrQueries.addAndGet(1L);
        }

        public Long getSelectQueryCount() {
            return nrQueries.get();
        }

        public void incrementCreateDatabase() {
            nrDatabases.addAndGet(1L);
        }
    }

    public static final class StateLogger {
        private final File loggerFile;
        private File curFile;
        private File queryPlanFile;
        private File reduceFile;
        private FileWriter logFileWriter;
        public FileWriter currentFileWriter;
        private FileWriter queryPlanFileWriter;
        private FileWriter reduceFileWriter;
        private static final List<String> INITIALIZED_PROVIDER_NAMES = new ArrayList<String>();
        private static final AtomicLong BUG_REPORT_IDS = new AtomicLong();
        private final boolean logEachSelect;
        private final boolean logQueryPlan;
        private final boolean useReducer;
        private final DatabaseProvider<?, ?, ?> databaseProvider;

        public StateLogger(String databaseName, DatabaseProvider<?, ?, ?> provider, MainOptions options) {
            File dir = new File(LOG_DIRECTORY, provider.getDBMSName());
            if (dir.exists() && !dir.isDirectory()) {
                throw new AssertionError(dir);
            }
            this.ensureLogDirectoryPrepared(dir, provider);
            this.loggerFile = StateLogger.createBugReportFile(dir, databaseName);
            this.logEachSelect = options.logEachSelect();
            if (this.logEachSelect) {
                this.curFile = new File(dir, databaseName + "-cur.log");
            }
            this.logQueryPlan = options.logQueryPlan();
            if (this.logQueryPlan) {
                this.queryPlanFile = new File(dir, databaseName + "-plan.log");
            }
            this.useReducer = options.useReducer();
            if (this.useReducer) {
                File reduceFileDir = new File(dir, "reduce");
                if (!reduceFileDir.exists()) {
                    reduceFileDir.mkdir();
                }
                this.reduceFile = new File(reduceFileDir, databaseName + "-reduce.log");
            }
            this.databaseProvider = provider;
        }

        /*
         * WARNING - Removed try catching itself - possible behaviour change.
         */
        private void ensureLogDirectoryPrepared(File dir, DatabaseProvider<?, ?, ?> provider) {
            List<String> list = INITIALIZED_PROVIDER_NAMES;
            synchronized (list) {
                if (INITIALIZED_PROVIDER_NAMES.contains(provider.getDBMSName())) {
                    return;
                }
                if (!dir.exists()) {
                    try {
                        Files.createDirectories(dir.toPath(), new FileAttribute[0]);
                    }
                    catch (IOException e) {
                        throw new AssertionError((Object)e);
                    }
                }
                File[] listFiles = dir.listFiles();
                assert (listFiles != null) : "directory was just created, so it should exist";
                for (File file : listFiles) {
                    if (file.isDirectory() || !StateLogger.isTransientCampaignLog(file)) continue;
                    try {
                        Files.deleteIfExists(file.toPath());
                    }
                    catch (IOException e) {
                        throw new AssertionError((Object)e);
                    }
                }
                INITIALIZED_PROVIDER_NAMES.add(provider.getDBMSName());
            }
        }

        static boolean isTransientCampaignLog(File file) {
            String fileName = file.getName();
            return fileName.endsWith("-cur.log") || fileName.endsWith("-plan.log");
        }

        static File createBugReportFile(File dir, String databaseName) {
            long timestamp = System.currentTimeMillis();
            long reportId = BUG_REPORT_IDS.incrementAndGet();
            return new File(dir, databaseName + "-bug-" + timestamp + "-" + reportId + ".log");
        }

        static FileWriter openFreshCurrentLog(File file) throws IOException {
            return new FileWriter(file, false);
        }

        private FileWriter getLogFileWriter() {
            if (this.logFileWriter == null) {
                try {
                    this.logFileWriter = new AlsoWriteToConsoleFileWriter(this.loggerFile);
                }
                catch (IOException e) {
                    throw new AssertionError((Object)e);
                }
            }
            return this.logFileWriter;
        }

        public FileWriter getCurrentFileWriter() {
            if (!this.logEachSelect) {
                throw new UnsupportedOperationException();
            }
            if (this.currentFileWriter == null) {
                try {
                    this.currentFileWriter = new FileWriter(this.curFile, false);
                }
                catch (IOException e) {
                    throw new AssertionError((Object)e);
                }
            }
            return this.currentFileWriter;
        }

        public FileWriter getQueryPlanFileWriter() {
            if (!this.logQueryPlan) {
                throw new UnsupportedOperationException();
            }
            if (this.queryPlanFileWriter == null) {
                try {
                    this.queryPlanFileWriter = new FileWriter(this.queryPlanFile, true);
                }
                catch (IOException e) {
                    throw new AssertionError((Object)e);
                }
            }
            return this.queryPlanFileWriter;
        }

        public FileWriter getReduceFileWriter() {
            if (!this.useReducer) {
                throw new UnsupportedOperationException();
            }
            if (this.reduceFileWriter == null) {
                try {
                    this.reduceFileWriter = new FileWriter(this.reduceFile, false);
                }
                catch (IOException e) {
                    throw new AssertionError((Object)e);
                }
            }
            return this.reduceFileWriter;
        }

        public void writeCurrent(StateToReproduce state) {
            if (!this.logEachSelect) {
                throw new UnsupportedOperationException();
            }
            this.printState(this.getCurrentFileWriter(), state);
            try {
                this.currentFileWriter.flush();
            }
            catch (IOException e) {
                e.printStackTrace();
            }
        }

        public void writeCurrent(String input) {
            this.write(this.databaseProvider.getLoggableFactory().createLoggable(input));
        }

        public void writeCurrentNoLineBreak(String input) {
            this.write(this.databaseProvider.getLoggableFactory().createLoggableWithNoLinebreak(input));
        }

        private void write(Loggable loggable) {
            if (!this.logEachSelect) {
                throw new UnsupportedOperationException();
            }
            try {
                this.getCurrentFileWriter().write(loggable.getLogString());
                this.currentFileWriter.flush();
            }
            catch (IOException e) {
                throw new AssertionError(e);
            }
        }

        public void writeQueryPlan(String queryPlan) {
            if (!this.logQueryPlan) {
                throw new UnsupportedOperationException();
            }
            try {
                this.getQueryPlanFileWriter().append(this.removeNamesFromQueryPlans(queryPlan));
                this.queryPlanFileWriter.flush();
            }
            catch (IOException e) {
                throw new AssertionError();
            }
        }

        public void logReducer(String reducerLog) {
            FileWriter reduceFileWriter = this.getReduceFileWriter();
            StringBuilder sb = new StringBuilder();
            sb.append("[reducer log] ");
            sb.append(reducerLog);
            try {
                reduceFileWriter.write(sb.toString());
            }
            catch (IOException e) {
                throw new AssertionError((Object)e);
            }
            finally {
                try {
                    reduceFileWriter.flush();
                }
                catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        public void logReduced(StateToReproduce state) {
            FileWriter reduceFileWriter = this.getReduceFileWriter();
            StringBuilder sb = new StringBuilder();
            for (Query<?> s : state.getStatements()) {
                sb.append(this.databaseProvider.getLoggableFactory().createLoggable(s.getLogString()).getLogString());
            }
            try {
                reduceFileWriter.write(sb.toString());
            }
            catch (IOException e) {
                throw new AssertionError((Object)e);
            }
            finally {
                try {
                    reduceFileWriter.flush();
                }
                catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        public File logException(Throwable reduce, StateToReproduce state) {
            if (this.isKnownNonBugError(reduce)) {
                return null;
            }
            Loggable stackTrace = this.getStackTrace(reduce);
            FileWriter logFileWriter2 = this.getLogFileWriter();
            try {
                this.printState(logFileWriter2, state);
                logFileWriter2.write(stackTrace.getLogString());
            }
            catch (IOException e) {
                throw new AssertionError((Object)e);
            }
            finally {
                try {
                    logFileWriter2.close();
                    this.logFileWriter = null;
                }
                catch (IOException e) {
                    e.printStackTrace();
                }
            }
            return this.loggerFile;
        }

        private boolean isKnownNonBugError(Throwable reduce) {
            StringWriter sw = new StringWriter();
            PrintWriter pw = new PrintWriter(sw);
            reduce.printStackTrace(pw);
            String exceptionStr = sw.toString();
            if (exceptionStr.contains("sqlancer.mysql.MySQLVisitor.visit")) {
                return true;
            }
            return exceptionStr.contains("Unknown column") && exceptionStr.contains("having clause");
        }

        public void discardCurrentLog() {
            if (!this.logEachSelect) {
                return;
            }
            try {
                if (this.currentFileWriter != null) {
                    this.currentFileWriter.close();
                    this.currentFileWriter = null;
                }
                Files.deleteIfExists(this.curFile.toPath());
            }
            catch (IOException e) {
                throw new AssertionError((Object)e);
            }
        }

        private Loggable getStackTrace(Throwable e1) {
            return this.databaseProvider.getLoggableFactory().convertStacktraceToLoggable(e1);
        }

        private void printState(FileWriter writer, StateToReproduce state) {
            StringBuilder sb = new StringBuilder();
            sb.append(this.databaseProvider.getLoggableFactory().getInfo(state.getDatabaseName(), state.getDatabaseVersion(), state.getSeedValue()).getLogString());
            for (Query<?> s : state.getStatements()) {
                sb.append(this.databaseProvider.getLoggableFactory().createLoggable(s.getLogString()).getLogString());
            }
            try {
                writer.write(sb.toString());
            }
            catch (IOException e) {
                throw new AssertionError((Object)e);
            }
        }

        private String removeNamesFromQueryPlans(String queryPlan) {
            String result = queryPlan;
            result = result.replaceAll("t[0-9]+", "t0");
            result = result.replaceAll("v[0-9]+", "v0");
            result = result.replaceAll("i[0-9]+", "i0");
            return result + "\n";
        }

        private static final class AlsoWriteToConsoleFileWriter
        extends FileWriter {
            AlsoWriteToConsoleFileWriter(File file) throws IOException {
                super(file);
            }

            @Override
            public Writer append(CharSequence arg0) throws IOException {
                System.err.println(arg0);
                return super.append(arg0);
            }

            @Override
            public void write(String str) throws IOException {
                System.err.println(str);
                super.write(str);
            }
        }
    }
}

