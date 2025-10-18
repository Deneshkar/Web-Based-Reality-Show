package com.example.demo.Service;

import com.example.demo.Config.VoteID;
import com.example.demo.DAO.VoteDAO;
import com.example.demo.Entity.Show;
import com.example.demo.Entity.Vote;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class VoteService {

    private final VoteDAO voteDAO;
    private final ShowService showService;

    public VoteService(VoteDAO voteDAO, @Lazy ShowService showService) {
        this.voteDAO = voteDAO;
        this.showService = showService;

        // Initialize VoteID counter with last session number from DB
        int lastNum = voteDAO.getLastSessionNumber();
        VoteID.initialize(lastNum);
    }

    public List<Vote> getAllSessions() {
        return voteDAO.findAll();
    }

    public List<Vote> getActiveSessions() {
        return voteDAO.findAll().stream().filter(Vote::isActive).toList();
    }

    public Optional<Vote> findSessionById(String sessionId) {
        return voteDAO.findById(sessionId);
    }

    public List<Vote> findSessionsByEpisode(String episodeId) {
        return voteDAO.findByEpisodeId(episodeId);
    }

    public void saveSession(Vote session) {
        if (session.getSessionId() == null || session.getSessionId().isBlank()) {
            session.setSessionId(VoteID.generateSessionId());
        }

        if (session.getStatus() == null || session.getStatus().isBlank()) {
            session.setStatus("Upcoming");
        }

        String validationError = validateSessionMessage(session);
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        Optional<Show> showOpt = showService.findShowById(session.getShow().getEpisodeId());
        if (showOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid episode selected.");
        }

        session.setShow(showOpt.get());
        voteDAO.save(session);
    }

    public int updateSession(Vote session) {
        String validationError = validateSessionMessage(session);
        if (validationError != null) {
            throw new IllegalArgumentException(validationError);
        }

        Optional<Show> showOpt = showService.findShowById(session.getShow().getEpisodeId());
        if (showOpt.isEmpty()) {
            throw new IllegalArgumentException("Invalid episode selected.");
        }

        session.setShow(showOpt.get());

        if (session.getStatus() == null || session.getStatus().isBlank()) {
            session.setStatus("Upcoming");
        }

        return voteDAO.update(session);
    }

    public int deleteSession(String sessionId) {
        return voteDAO.delete(sessionId);
     }

    public boolean validateSession(Vote session) {
        String msg = validateSessionMessage(session);
        return msg == null;
    }

    private String validateSessionMessage(Vote session) {
        if (session == null) return "Invalid session data.";
        if (session.getShow() == null || session.getShow().getEpisodeId() == null) {
            return "Please select an episode.";
        }
        if (session.getStartTime() == null || session.getEndTime() == null) {
            return "Please select start and end date/time.";
        }
        LocalDateTime now = LocalDateTime.now();
        if (session.getEndTime().isBefore(session.getStartTime())) {
            return "End time must be after start time.";
        }
        if (session.getEndTime().isBefore(now)) {
            return "End date should be in present or future.";
        }
        if (session.getStartTime().isBefore(now)) {
            return "Start date should be in present or future.";
        }
        if (session.getMaxVotesPerUser() < 0) {
            return "Max votes per user must be 0 or greater.";
        }
        return null;
    }
}

