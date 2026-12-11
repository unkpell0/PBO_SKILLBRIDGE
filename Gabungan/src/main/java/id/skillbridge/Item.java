package id.skillbridge;

/** Item untuk JComboBox: simpan id, tampilkan label. */
record Item(int id, String label) {
    @Override
    public String toString() {
        return label;
    }
}
