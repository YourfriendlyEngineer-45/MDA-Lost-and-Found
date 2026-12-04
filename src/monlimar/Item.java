package monlimar;
public class Item {
    public int id;
    public String name;
    public String category;
    public String description;
    public String dateFound;
    public boolean claimed;
    public String imageData;
    public Item(int id, String name, String category, String description, String dateFound, boolean claimed, String imageData) {
        this.id = id; this.name = name; this.category = category; this.description = description; this.dateFound = dateFound; this.claimed = claimed; this.imageData = imageData;
    }
    public int getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getDescription() { return description; }
    public String getDateFound() { return dateFound; }
    public boolean isClaimed() { return claimed; }
    public String getImageData() { return imageData; }
    public void setClaimed(boolean claimed) { this.claimed = claimed; }
    public void setImageData(String imageData) { this.imageData = imageData; }
}
