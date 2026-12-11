package src.main.java;
/** Item untuk JComboBox: simpan id, tampilkan label. */
record Item(int id, String label) {
    @Override
    public String toString() {
        return label;
    }
}
