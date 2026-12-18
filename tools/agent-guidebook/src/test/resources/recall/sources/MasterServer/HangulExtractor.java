public String extractChoseongs(String src) {
    StringBuilder sb = new StringBuilder();

    for (Character ch : src.toCharArray()) {
        int unicode = (int) ch;
        if (!isHangul(unicode)) {
            sb.append(ch);
            continue;
        }
        int code = unicode - 0xAC00;
        int idx = code / (JUNGSEONGS_COUNT * JONGSEONGS_COUNT);
        sb.append(choseongs.get(idx));
    }

    System.out.println(sb.toString());
    return sb.toString();
}
