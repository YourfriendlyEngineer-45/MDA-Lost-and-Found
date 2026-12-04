package monlimar;

public class Item {
    public int id;
    public String name;
    public String category;
    public String description;
    public String timeFound;
    public String claimedBy;
    public String timeObserved;
    public String exactLocation;
    public String claimantId;
    public String claimantRole;
    public String dateFound;
    public boolean claimed;
    public String imageData;

    public Item(int id, String name, String category, String description, String dateFound, boolean claimed, String imageData) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.description = description;
        this.dateFound = dateFound;
        this.claimed = claimed;
        this.imageData = imageData;
        this.claimedBy = "";
        this.claimantId = "";
        this.claimantRole = "";
        this.timeObserved = "";
        this.exactLocation = "";
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getTimeFound() { return timeFound; }
    public void setTimeFound(String timeFound) { this.timeFound = timeFound; }
    public String getClaimedBy() { return claimedBy; }
    public void setClaimedBy(String claimedBy) { this.claimedBy = claimedBy; }
    public String getTimeObserved() { return timeObserved; }
    public void setTimeObserved(String timeObserved) { this.timeObserved = timeObserved; }
    public String getExactLocation() { return exactLocation; }
    public void setExactLocation(String exactLocation) { this.exactLocation = exactLocation; }
    public String getDateFound() { return dateFound; }
    public boolean isClaimed() { return claimed; }
    public String getImageData() { return imageData; }
    public void setClaimed(boolean claimed) { this.claimed = claimed; }
    public void setImageData(String imageData) { this.imageData = imageData; }
}
