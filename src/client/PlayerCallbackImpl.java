package client;

import common.*;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class PlayerCallbackImpl extends UnicastRemoteObject implements IPlayerCallback {

    private final QuizSwingUI ui;
    private volatile Question currentQuestion;

    public PlayerCallbackImpl(QuizSwingUI ui) throws RemoteException {
        super();
        this.ui = ui;
    }

    @Override
    public void onQuestionReceived(Question q, int timeout) throws RemoteException {
        this.currentQuestion = q;
        ui.displayQuestion(q, timeout);
    }

    @Override
    public void onScoreUpdate(ScoreBoard sb) throws RemoteException {
        ui.displayScoreBoard(sb);
    }

    @Override
    public void onGameEvent(GameEvent ev) throws RemoteException {
        ui.displayEvent(ev);
    }

    @Override
    public void onGameOver(ScoreBoard final_) throws RemoteException {
        ui.displayGameOver(final_);
    }

    @Override
    public void onChatMessage(String from, String message) throws RemoteException {
        ui.displayChat(from, message);
    }

    @Override
    public void onPing() throws RemoteException { /* keepalive */ }

    public Question getCurrentQuestion() { return currentQuestion; }
}