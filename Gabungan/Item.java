/** Item untuk JComboBox: menyimpan id, menampilkan label. */
public record Item(int id, String label) {
    @Override
    public String toString() {
        return label;
    }
}